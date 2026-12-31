package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
import kotlin.random.Random

object WavCodec {
    const val SAMPLE_RATE = 44100

    fun computePeaks(samples: FloatArray, targetBins: Int = 96): FloatArray {
        if (samples.isEmpty()) return FloatArray(targetBins)
        val out = FloatArray(targetBins)
        val step = (samples.size.toFloat() / targetBins).coerceAtLeast(1f)
        for (b in 0 until targetBins) {
            val start = (b * step).toInt().coerceIn(0, samples.size - 1)
            val end = ((b + 1) * step).toInt().coerceIn(start + 1, samples.size)
            var pk = 0f
            val stride = ((end - start) / 64).coerceAtLeast(1)
            var i = start
            while (i < end) {
                val v = abs(samples[i])
                if (v > pk) pk = v
                i += stride
            }
            out[b] = pk.coerceIn(0f, 1f)
        }
        return out
    }

    fun writeStereoWav(
        out: OutputStream,
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int = SAMPLE_RATE,
        bitDepth: Int = 16
    ) {
        val bitsPerSample = when (bitDepth) {
            24 -> 24
            32 -> 32
            else -> 16
        }
        val audioFormat: Short = if (bitsPerSample == 32) 3 else 1 // 3 = IEEE Float, 1 = Linear PCM
        val frames = min(left.size, right.size)
        val numChannels = 2
        val blockAlign = numChannels * (bitsPerSample / 8)
        val byteRate = sampleRate * blockAlign
        val dataSize = frames * blockAlign
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)

        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(audioFormat)
        header.putShort(numChannels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)
        out.write(header.array())

        val chunkFrames = 2048
        val buf = ByteBuffer.allocate(chunkFrames * blockAlign).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 0
        while (offset < frames) {
            val n = min(chunkFrames, frames - offset)
            buf.clear()
            when (bitsPerSample) {
                32 -> {
                    for (i in 0 until n) {
                        buf.putFloat(left[offset + i].coerceIn(-1f, 1f))
                        buf.putFloat(right[offset + i].coerceIn(-1f, 1f))
                    }
                }
                24 -> {
                    for (i in 0 until n) {
                        val l = (left[offset + i].coerceIn(-1f, 1f) * 8_388_607f).roundToInt().coerceIn(-8_388_608, 8_388_607)
                        val r = (right[offset + i].coerceIn(-1f, 1f) * 8_388_607f).roundToInt().coerceIn(-8_388_608, 8_388_607)
                        buf.put((l and 0xFF).toByte())
                        buf.put(((l shr 8) and 0xFF).toByte())
                        buf.put(((l shr 16) and 0xFF).toByte())
                        buf.put((r and 0xFF).toByte())
                        buf.put(((r shr 8) and 0xFF).toByte())
                        buf.put(((r shr 16) and 0xFF).toByte())
                    }
                }
                else -> {
                    for (i in 0 until n) {
                        val l = (left[offset + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                        val r = (right[offset + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                        buf.putShort(l)
                        buf.putShort(r)
                    }
                }
            }
            out.write(buf.array(), 0, n * blockAlign)
            offset += n
        }
        out.flush()
    }

    fun estimateExportSizeBytes(durationSec: Double, format: ExportFormat, quality: ExportQuality): Long {
        val sec = durationSec.coerceAtLeast(1.0)
        return when (format) {
            ExportFormat.WAV -> (sec * quality.sampleRate * 2 * (quality.bitDepth / 8)).toLong() + 44L
            ExportFormat.M4A, ExportFormat.MP3 -> ((sec * quality.bitRate) / 8.0).toLong() + 4096L
        }
    }

    /**
     * Real stereo AAC-LC (.m4a) export using Android's built-in MediaCodec + MediaMuxer.
     * Works natively on Android 7–15 with zero extra dependencies.
     */
    fun writeStereoM4a(
        tempFile: java.io.File,
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int = SAMPLE_RATE,
        bitRate: Int = 256_000
    ): Boolean {
        val frames = min(left.size, right.size)
        if (frames <= 0) return false
        var codec: MediaCodec? = null
        var muxer: android.media.MediaMuxer? = null
        return try {
            val encSr = if (sampleRate > 48000) 48000 else sampleRate
            val encL = if (encSr != sampleRate) resampleFloat(left, sampleRate, encSr) else left
            val encR = if (encSr != sampleRate) resampleFloat(right, sampleRate, encSr) else right
            val encFrames = min(encL.size, encR.size)
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, encSr, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, android.media.MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = android.media.MediaMuxer(tempFile.absolutePath, android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val info = MediaCodec.BufferInfo()
            var trackIndex = -1
            var muxerStarted = false
            var inputFrame = 0
            var inputDone = false
            var outputDone = false
            val maxSamplesPerBuf = 1024

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        buf.clear()
                        if (inputFrame >= encFrames) {
                            codec.queueInputBuffer(inIdx, 0, 0, (inputFrame * 1_000_000L) / encSr, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val maxCapFrames = (buf.remaining() / 4).coerceAtMost(maxSamplesPerBuf)
                            val count = min(maxCapFrames, encFrames - inputFrame)
                            buf.order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until count) {
                                val l = (encL[inputFrame + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                val r = (encR[inputFrame + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                buf.putShort(l)
                                buf.putShort(r)
                            }
                            val ptsUs = (inputFrame * 1_000_000L) / encSr
                            codec.queueInputBuffer(inIdx, 0, count * 4, ptsUs, 0)
                            inputFrame += count
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && muxerStarted && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone -> break
                }
            }
            muxerStarted && tempFile.exists() && tempFile.length() > 100
        } catch (_: Throwable) {
            false
        } finally {
            try { codec?.stop(); codec?.release() } catch (_: Throwable) {}
            try { muxer?.stop(); muxer?.release() } catch (_: Throwable) {}
        }
    }

    /**
     * Checks if the current Android device provides a real hardware/software MP3 encoder.
     */
    fun isMp3EncoderAvailable(): Boolean = try {
        val list = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
        list.codecInfos.any { ci ->
            ci.isEncoder && ci.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_AUDIO_MPEG, ignoreCase = true) }
        }
    } catch (_: Throwable) { false }

    /**
     * Encodes real MP3 if the device exposes an MPEG encoder via MediaCodec.
     * Never silently writes fake WAV bytes under an .mp3 name.
     */
    fun writeStereoMp3IfSupported(
        out: OutputStream,
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int = SAMPLE_RATE,
        bitRate: Int = 192_000
    ): Boolean {
        if (!isMp3EncoderAvailable()) return false
        val frames = min(left.size, right.size)
        if (frames <= 0) return false
        var codec: MediaCodec? = null
        return try {
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_MPEG, sampleRate, 2).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_MPEG)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputFrame = 0
            var inputDone = false
            var outputDone = false
            val maxSamplesPerBuf = 1152

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        buf.clear()
                        if (inputFrame >= frames) {
                            codec.queueInputBuffer(inIdx, 0, 0, (inputFrame * 1_000_000L) / sampleRate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val count = min((buf.remaining() / 4).coerceAtMost(maxSamplesPerBuf), frames - inputFrame)
                            buf.order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until count) {
                                val l = (left[inputFrame + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                val r = (right[inputFrame + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                buf.putShort(l); buf.putShort(r)
                            }
                            codec.queueInputBuffer(inIdx, 0, count * 4, (inputFrame * 1_000_000L) / sampleRate, 0)
                            inputFrame += count
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val chunk = ByteArray(info.size)
                        outBuf.get(chunk)
                        out.write(chunk)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) break
            }
            out.flush()
            true
        } catch (_: Throwable) {
            false
        } finally {
            try { codec?.stop(); codec?.release() } catch (_: Throwable) {}
        }
    }

    /**
     * Decodes any Android-supported audio file (WAV, MP3, M4A, AAC, OGG) via MediaExtractor + MediaCodec
     * down to mono FloatArray for DAW clips (capped at 60 seconds to keep RAM nimble on mobile).
     */
    fun decodeUriToMonoPcm(context: Context, uri: Uri, maxSeconds: Int = 60): Pair<FloatArray, Int>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            extractor.selectTrack(trackIndex)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else SAMPLE_RATE
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1

            val dec = MediaCodec.createDecoderByType(mime)
            codec = dec
            dec.configure(format, null, null, 0)
            dec.start()

            val info = MediaCodec.BufferInfo()
            val maxSrcSamples = srcRate * maxSeconds
            var acc = FloatArray(min(maxSrcSamples, srcRate * 16))
            var outLen = 0
            var inputDone = false
            var outputDone = false

            while (!outputDone && outLen < maxSrcSamples) {
                if (!inputDone) {
                    val inIdx = dec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = dec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            dec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = dec.dequeueOutputBuffer(info, 5000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = dec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIdx >= 0 -> {
                        val buf = dec.getOutputBuffer(outIdx)
                        if (buf != null && info.size > 0) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val shortBuf = buf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val safeCh = channels.coerceAtLeast(1)
                            val frames = totalShorts / safeCh
                            if (outLen + frames > acc.size && acc.size < maxSrcSamples) {
                                acc = acc.copyOf(min(maxSrcSamples, max(acc.size * 2, outLen + frames)))
                            }
                            val writable = min(frames, acc.size - outLen)
                            for (f in 0 until writable) {
                                var sum = 0f
                                for (c in 0 until safeCh) {
                                    sum += shortBuf.get() / 32768f
                                }
                                acc[outLen++] = (sum / safeCh).coerceIn(-1f, 1f)
                            }
                        }
                        dec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone -> break
                }
            }

            val raw = acc.copyOf(outLen)
            val resampled = if (srcRate != SAMPLE_RATE && raw.isNotEmpty()) {
                resampleFloat(raw, srcRate, SAMPLE_RATE)
            } else raw
            resampled to SAMPLE_RATE
        } catch (_: Throwable) {
            null
        } finally {
            try { codec?.stop() } catch (_: Throwable) {}
            try { codec?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }
    }

    /**
     * Decodes any Android-supported audio file (WAV, MP3, M4A, AAC, OGG) into separate L/R
     * FloatArrays (44.1 kHz, capped at maxSeconds) for true stereo Mix Doctor analysis and
     * Mid/Side vocal/beat separation. Returns (left, right, sampleRate, wasTrulyStereo).
     */
    data class StereoPcm(
        val left: FloatArray,
        val right: FloatArray,
        val sampleRate: Int,
        val isStereo: Boolean
    )

    fun decodeUriToStereoPcm(context: Context, uri: Uri, maxSeconds: Int = 60): StereoPcm? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            extractor.selectTrack(trackIndex)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else SAMPLE_RATE
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1

            val dec = MediaCodec.createDecoderByType(mime)
            codec = dec
            dec.configure(format, null, null, 0)
            dec.start()

            val info = MediaCodec.BufferInfo()
            val maxSrcSamples = srcRate * maxSeconds
            var accL = FloatArray(min(maxSrcSamples, srcRate * 16))
            var accR = FloatArray(min(maxSrcSamples, srcRate * 16))
            var outLen = 0
            var inputDone = false
            var outputDone = false

            while (!outputDone && outLen < maxSrcSamples) {
                if (!inputDone) {
                    val inIdx = dec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = dec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            dec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = dec.dequeueOutputBuffer(info, 5000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = dec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIdx >= 0 -> {
                        val buf = dec.getOutputBuffer(outIdx)
                        if (buf != null && info.size > 0) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val shortBuf = buf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val safeCh = channels.coerceAtLeast(1)
                            val frames = totalShorts / safeCh
                            if (outLen + frames > accL.size && accL.size < maxSrcSamples) {
                                val newSize = min(maxSrcSamples, max(accL.size * 2, outLen + frames))
                                accL = accL.copyOf(newSize)
                                accR = accR.copyOf(newSize)
                            }
                            val writable = min(frames, accL.size - outLen)
                            for (f in 0 until writable) {
                                if (safeCh >= 2) {
                                    val l = (shortBuf.get() / 32768f).coerceIn(-1f, 1f)
                                    val r = (shortBuf.get() / 32768f).coerceIn(-1f, 1f)
                                    for (c in 2 until safeCh) shortBuf.get()
                                    accL[outLen] = l
                                    accR[outLen] = r
                                } else {
                                    val m = (shortBuf.get() / 32768f).coerceIn(-1f, 1f)
                                    accL[outLen] = m
                                    accR[outLen] = m
                                }
                                outLen++
                            }
                        }
                        dec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone -> break
                }
            }

            val rawL = accL.copyOf(outLen)
            val rawR = accR.copyOf(outLen)
            val finalL = if (srcRate != SAMPLE_RATE && rawL.isNotEmpty()) resampleFloat(rawL, srcRate, SAMPLE_RATE) else rawL
            val finalR = if (srcRate != SAMPLE_RATE && rawR.isNotEmpty()) resampleFloat(rawR, srcRate, SAMPLE_RATE) else rawR

            // Verify actual L/R difference so dual-mono files are labeled honestly
            var sideEnergy = 0.0
            var midEnergy = 0.0
            val stride = (finalL.size / 4096).coerceAtLeast(1)
            var idx = 0
            while (idx < finalL.size) {
                val m = 0.5 * (finalL[idx] + finalR[idx])
                val s = 0.5 * (finalL[idx] - finalR[idx])
                midEnergy += m * m
                sideEnergy += s * s
                idx += stride
            }
            val trulyStereo = channels >= 2 && sideEnergy > midEnergy * 0.0025
            StereoPcm(finalL, finalR, SAMPLE_RATE, trulyStereo)
        } catch (_: Throwable) {
            null
        } finally {
            try { codec?.stop() } catch (_: Throwable) {}
            try { codec?.release() } catch (_: Throwable) {}
            try { extractor.release() } catch (_: Throwable) {}
        }
    }

    fun resampleFloat(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (input.isEmpty() || srcRate == dstRate || srcRate <= 0 || dstRate <= 0) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val i0 = pos.toInt().coerceIn(0, input.size - 1)
            val i1 = (i0 + 1).coerceAtMost(input.size - 1)
            val frac = (pos - i0).toFloat()
            out[i] = input[i0] * (1f - frac) + input[i1] * frac
        }
        return out
    }

    /**
     * Generates a clean, musical 4-bar studio starter session using real DSP synthesis so the
     * user immediately hears live multi-track audio and can test all 23 FX & mastering controls.
     */
    fun createStarterTracks(bpm: Int = 116): List<StudioTrack> {
        val beatSec = 60.0 / bpm
        val barSec = beatSec * 4.0
        val bars = 4
        val totalSec = barSec * bars
        val n = (totalSec * SAMPLE_RATE).toInt()
        val rng = Random(42)

        // 1. Drums stem (kick, clap/snare, closed hi-hats)
        val drums = FloatArray(n)
        for (bar in 0 until bars) {
            for (step in 0 until 16) {
                val tStart = ((bar * 4.0 + step * 0.25) * beatSec * SAMPLE_RATE).toInt()
                // Kick on 0, 4, 8, 10, 12
                if (step == 0 || step == 4 || step == 8 || step == 10 || step == 12) {
                    val len = min((0.28 * SAMPLE_RATE).toInt(), n - tStart)
                    var phase = 0.0
                    for (i in 0 until len) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val f = 46.0 + 125.0 * exp(-t * 28.0)
                        phase += 2.0 * PI * f / SAMPLE_RATE
                        val env = exp(-t * 9.5).toFloat()
                        drums[tStart + i] += sin(phase).toFloat() * env * 0.72f
                    }
                }
                // Snare / Clap on 4, 12
                if (step == 4 || step == 12) {
                    val len = min((0.18 * SAMPLE_RATE).toInt(), n - tStart)
                    for (i in 0 until len) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val env = exp(-t * 19.0).toFloat()
                        val noise = (rng.nextFloat() * 2f - 1f) * 0.42f
                        val body = sin(2.0 * PI * 195.0 * t).toFloat() * exp(-t * 25.0).toFloat() * 0.25f
                        drums[tStart + i] += (noise + body) * env
                    }
                }
                // Hi-hat on even 16ths + swing accent
                if (step % 2 == 0 || step == 15) {
                    val len = min((0.065 * SAMPLE_RATE).toInt(), n - tStart)
                    val accent = if (step % 4 == 2) 0.22f else 0.12f
                    var prev = 0f
                    for (i in 0 until len) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val env = exp(-t * 62.0).toFloat()
                        val raw = rng.nextFloat() * 2f - 1f
                        val hp = raw - prev
                        prev = raw
                        drums[tStart + i] += hp * env * accent
                    }
                }
            }
        }
        normalizePeak(drums, 0.85f)

        // 2. Sub/Warm Bass stem (Am - F - C - G)
        val bass = FloatArray(n)
        val bassFreqs = doubleArrayOf(110.0, 87.31, 130.81, 98.0) // A2, F2, C3, G2
        for (bar in 0 until bars) {
            val freq = bassFreqs[bar % bassFreqs.size]
            val hits = listOf(0.0, 1.5, 2.5, 3.0)
            for (h in hits) {
                val start = ((bar * 4.0 + h) * beatSec * SAMPLE_RATE).toInt()
                val len = min((beatSec * 0.85 * SAMPLE_RATE).toInt(), n - start)
                for (i in 0 until len) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val atk = (t / 0.012).coerceAtMost(1.0)
                    val dec = exp(-t * 3.1)
                    val env = (atk * dec).toFloat()
                    val sig = sin(2.0 * PI * freq * t).toFloat() * 0.72f +
                        sin(4.0 * PI * freq * t).toFloat() * 0.22f +
                        sin(6.0 * PI * freq * t).toFloat() * 0.06f
                    bass[start + i] += tanh(sig * 1.4f) * env * 0.65f
                }
            }
        }
        normalizePeak(bass, 0.78f)

        // 3. Warm Rhodes/Pad Chords stem (Am7 - Fmaj7 - Cmaj7 - G6)
        val chords = FloatArray(n)
        val chordNotes = arrayOf(
            doubleArrayOf(220.0, 261.63, 329.63, 392.0),
            doubleArrayOf(174.61, 220.0, 261.63, 329.63),
            doubleArrayOf(261.63, 329.63, 392.0, 493.88),
            doubleArrayOf(196.0, 246.94, 293.66, 329.63)
        )
        for (bar in 0 until bars) {
            val freqs = chordNotes[bar % chordNotes.size]
            val start = (bar * barSec * SAMPLE_RATE).toInt()
            val len = min((barSec * SAMPLE_RATE).toInt(), n - start)
            for (i in 0 until len) {
                val t = i.toDouble() / SAMPLE_RATE
                val atk = (t / 0.09).coerceAtMost(1.0)
                val rel = ((barSec - t) / 0.22).coerceIn(0.0, 1.0)
                val env = (atk * rel * (0.65 + 0.35 * exp(-t * 1.1))).toFloat()
                var s = 0f
                for (f in freqs) {
                    s += (sin(2.0 * PI * f * t).toFloat() * 0.75f + sin(4.0 * PI * f * t).toFloat() * 0.16f)
                }
                chords[start + i] += (s / freqs.size) * env * 0.55f
            }
        }
        normalizePeak(chords, 0.68f)

        val drumClip = AudioClip(
            name = "Drums_01_Full",
            startSec = 0.0,
            durationSec = totalSec,
            samples = drums,
            peaks = computePeaks(drums, 128),
            colorHex = TRACK_PALETTE[1] // Crimson Red
        )
        val bassClip = AudioClip(
            name = "Picked Bass",
            startSec = 0.0,
            durationSec = totalSec,
            samples = bass,
            peaks = computePeaks(bass, 128),
            colorHex = TRACK_PALETTE[0] // Royal Blue
        )
        val chordClip = AudioClip(
            name = "Guitars / Pad",
            startSec = 0.0,
            durationSec = totalSec,
            samples = chords,
            peaks = computePeaks(chords, 128),
            colorHex = TRACK_PALETTE[2] // Magenta Pink
        )

        return listOf(
            StudioTrack(
                name = "Lead Vocal",
                colorHex = TRACK_PALETTE[0],
                volume = 0.90f,
                sendReverb = 0.28f,
                sendDelay = 0.20f,
                armed = true,
                routing = RoutingBus.VOC,
                fx = TrackFxChain(
                    grandTune = GrandTuneParams(enabled = true, autoDetect = true, rootNote = 7, scale = MusicalScale.MAJOR),
                    compressor = CompressorParams(enabled = true, thresholdDb = -18f, ratio = 3.2f, makeupDb = 2.0f),
                    peq2 = Peq2Params(enabled = true),
                    stereoReverb = StereoReverbParams(enabled = false)
                )
            ),
            StudioTrack(
                name = "Drums",
                colorHex = TRACK_PALETTE[1],
                volume = 0.86f,
                sendReverb = 0.08f,
                sendDelay = 0.02f,
                routing = RoutingBus.BEAT,
                clips = listOf(drumClip),
                fx = TrackFxChain(
                    compressor = CompressorParams(enabled = true, thresholdDb = -16f, ratio = 3.5f, makeupDb = 1.5f),
                    oneKnobPunchy = OneKnobPunchyParams(enabled = true, punch = 0.35f)
                )
            ),
            StudioTrack(
                name = "Guitars",
                colorHex = TRACK_PALETTE[2],
                volume = 0.72f,
                sendReverb = 0.32f,
                sendDelay = 0.22f,
                routing = RoutingBus.MST,
                clips = listOf(chordClip),
                fx = TrackFxChain(
                    chorus = ChorusParams(enabled = true, rateHz = 0.65f, depth = 0.4f, mix = 0.28f),
                    stereoReverb = StereoReverbParams(enabled = true, roomSize = 0.62f, mix = 0.32f)
                )
            ),
            StudioTrack(
                name = "Picked Bass",
                colorHex = TRACK_PALETTE[3],
                volume = 0.78f,
                sendReverb = 0.0f,
                sendDelay = 0.0f,
                routing = RoutingBus.BEAT,
                clips = listOf(bassClip),
                fx = TrackFxChain(
                    eq4Band = FourBandEqParams(enabled = true, lowGainDb = 2.0f, highGainDb = -1.5f),
                    multibandComp = MultibandCompParams(enabled = true)
                )
            )
        )
    }

    private fun normalizePeak(samples: FloatArray, targetPeak: Float) {
        var pk = 0f
        for (s in samples) {
            val a = abs(s)
            if (a > pk) pk = a
        }
        if (pk > 1e-4f) {
            val gain = targetPeak / pk
            for (i in samples.indices) samples[i] *= gain
        }
    }
}
