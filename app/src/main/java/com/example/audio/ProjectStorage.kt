package com.example.audio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Lightweight, zero-dependency local project persistence engine:
 * - Saves each project's metadata, tracks, FX, automation, loop region & clips under filesDir/projects/<id>/
 * - Stores clip audio waveforms as lossless 16-bit mono PCM .pcm files (fast & tiny)
 * - Tracks the last opened project so reopening the app can resume right where the user left off
 */
object ProjectStorage {
    private const val DIR_PROJECTS = "studio_projects"
    private const val FILE_LAST = "last_project_id.txt"

    private fun rootDir(context: Context): File = File(context.filesDir, DIR_PROJECTS).apply { mkdirs() }
    private fun projectDir(context: Context, id: String): File = File(rootDir(context), id).apply { mkdirs() }

    fun getLastProjectId(context: Context): String? {
        return try {
            val f = File(rootDir(context), FILE_LAST)
            if (f.exists()) f.readText().trim().takeIf { it.isNotEmpty() } else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun setLastProjectId(context: Context, id: String) {
        try {
            File(rootDir(context), FILE_LAST).writeText(id)
        } catch (_: Throwable) {}
    }

    fun listProjects(context: Context): List<ProjectSummary> {
        val root = rootDir(context)
        val dirs = root.listFiles { f -> f.isDirectory } ?: return emptyList()
        return dirs.mapNotNull { dir ->
            val meta = File(dir, "project.json")
            if (!meta.exists()) return@mapNotNull null
            try {
                val obj = JSONObject(meta.readText())
                ProjectSummary(
                    id = obj.optString("id", dir.name),
                    name = obj.optString("name", "Untitled Session"),
                    bpm = obj.optInt("bpm", 116),
                    trackCount = obj.optJSONArray("tracks")?.length() ?: 0,
                    updatedAtMs = obj.optLong("updatedAtMs", meta.lastModified())
                )
            } catch (_: Throwable) { null }
        }.sortedByDescending { it.updatedAtMs }
    }

    fun deleteProject(context: Context, projectId: String) {
        try {
            val dir = File(rootDir(context), projectId)
            if (dir.exists()) dir.deleteRecursively()
            if (getLastProjectId(context) == projectId) {
                File(rootDir(context), FILE_LAST).delete()
            }
        } catch (_: Throwable) {}
    }

    fun saveProject(context: Context, state: StudioUiState) {
        val id = state.currentProjectId.ifBlank { UUID.randomUUID().toString() }
        val dir = projectDir(context, id)
        val clipsDir = File(dir, "clips").apply { mkdirs() }

        try {
            val tracksArr = JSONArray()
            val validClipFiles = HashSet<String>()

            for (tr in state.tracks) {
                val clipsArr = JSONArray()
                for (clip in tr.clips) {
                    val fileName = "${clip.id}.pcm"
                    validClipFiles.add(fileName)
                    val clipFile = File(clipsDir, fileName)
                    if (!clipFile.exists() || clipFile.length() != clip.samples.size * 2L) {
                        writeMonoPcm16(clipFile, clip.samples)
                    }
                    clipsArr.put(JSONObject().apply {
                        put("id", clip.id)
                        put("name", clip.name)
                        put("startSec", clip.startSec)
                        put("offsetSec", clip.offsetSec)
                        put("durationSec", clip.durationSec)
                        put("sampleRate", clip.sampleRate)
                        put("colorHex", clip.colorHex)
                        put("gain", clip.gain.toDouble())
                        put("fadeInSec", clip.fadeInSec.toDouble())
                        put("fadeOutSec", clip.fadeOutSec.toDouble())
                        put("transposeSemitones", clip.transposeSemitones)
                        put("reversed", clip.reversed)
                        put("stretchRatio", clip.stretchRatio.toDouble())
                    })
                }

                val volPts = JSONArray().apply {
                    tr.volumePoints.forEach { put(JSONObject().put("t", it.timeSec).put("v", it.value.toDouble())) }
                }
                val panPts = JSONArray().apply {
                    tr.panPoints.forEach { put(JSONObject().put("t", it.timeSec).put("v", it.value.toDouble())) }
                }

                tracksArr.put(JSONObject().apply {
                    put("id", tr.id)
                    put("name", tr.name)
                    put("colorHex", tr.colorHex)
                    put("volume", tr.volume.toDouble())
                    put("pan", tr.pan.toDouble())
                    put("sendReverb", tr.sendReverb.toDouble())
                    put("sendDelay", tr.sendDelay.toDouble())
                    put("muted", tr.muted)
                    put("solo", tr.solo)
                    put("armed", tr.armed)
                    put("monitor", tr.monitor)
                    put("routing", tr.routing.name)
                    put("role", tr.role.name)
                    put("clips", clipsArr)
                    put("volumePoints", volPts)
                    put("panPoints", panPts)
                    // Persist 100% of ALL FX enabled states & parameters via ProGuard-safe FxStateCodec
                    put("fxChain", FxStateCodec.encodeTrackFx(tr.fx))
                })
            }

            // Clean up orphaned deleted clip files
            clipsDir.listFiles()?.forEach { f ->
                if (f.name !in validClipFiles) f.delete()
            }

            val rootJson = JSONObject().apply {
                put("id", id)
                put("name", state.currentProjectName.ifBlank { "My Session" })
                put("bpm", state.bpm)
                put("playheadSec", state.playheadSec)
                put("loopEnabled", state.loopEnabled)
                put("loopStartSec", state.loopStartSec)
                put("loopEndSec", state.loopEndSec)
                put("selectedTrackId", state.selectedTrackId)
                put("selectedFx", state.selectedFx.name)
                put("metronomeEnabled", state.metronomeEnabled)
                put("metronomeInRecord", state.audioSettings.metronomeInRecord)
                put("directMonitorBypassFx", state.audioSettings.directMonitorBypassFx)
                put("latencyOffsetMs", state.audioSettings.latencyOffsetMs.toDouble())
                put("lowLatencyMode", state.audioSettings.lowLatencyMode)
                put("bufferSize", state.audioSettings.bufferSize)
                put("audioEngineVersion", 36)
                put("masterGain", state.master.gain.toDouble())
                put("master", FxStateCodec.encodeMaster(state.master))
                put("sendReverb", FxStateCodec.encodeReverb(state.sendReverb))
                put("sendDelay", FxStateCodec.encodeDelay(state.sendDelay))
                put("masterProfile", state.activeMasterProfile.name)
                put("updatedAtMs", System.currentTimeMillis())
                put("tracks", tracksArr)
            }

            File(dir, "project.json").writeText(rootJson.toString())
            setLastProjectId(context, id)
        } catch (_: Throwable) {}
    }

    data class LoadedProject(
        val id: String,
        val name: String,
        val bpm: Int,
        val playheadSec: Double,
        val loopEnabled: Boolean,
        val loopStartSec: Double,
        val loopEndSec: Double,
        val selectedTrackId: String,
        val metronomeEnabled: Boolean,
        val metronomeInRecord: Boolean,
        val directMonitorBypassFx: Boolean,
        val latencyOffsetMs: Float,
        val masterGain: Float,
        val master: MasterParams,
        val sendReverb: StereoReverbParams,
        val sendDelay: PingPongDelayParams,
        val selectedFx: FxType,
        val lowLatencyMode: Boolean,
        val bufferSize: Int,
        val masterProfile: MasterProfile,
        val tracks: List<StudioTrack>
    )

    fun loadProject(context: Context, id: String): LoadedProject? {
        val dir = File(rootDir(context), id)
        val metaFile = File(dir, "project.json")
        if (!metaFile.exists()) return null
        val clipsDir = File(dir, "clips")

        return try {
            val obj = JSONObject(metaFile.readText())
            val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
            val tracks = mutableListOf<StudioTrack>()

            for (i in 0 until tracksArr.length()) {
                val tj = tracksArr.getJSONObject(i)
                val clipsArr = tj.optJSONArray("clips") ?: JSONArray()
                val clips = mutableListOf<AudioClip>()
                for (c in 0 until clipsArr.length()) {
                    val cj = clipsArr.getJSONObject(c)
                    val cid = cj.getString("id")
                    val clipFile = File(clipsDir, "$cid.pcm")
                    if (!clipFile.exists()) continue
                    val pcm = readMonoPcm16(clipFile)
                    if (pcm.isEmpty()) continue
                    clips.add(
                        AudioClip(
                            id = cid,
                            name = cj.optString("name", "Audio Clip"),
                            startSec = cj.optDouble("startSec", 0.0),
                            offsetSec = cj.optDouble("offsetSec", 0.0),
                            durationSec = cj.optDouble("durationSec", pcm.size.toDouble() / WavCodec.SAMPLE_RATE),
                            samples = pcm,
                            sampleRate = cj.optInt("sampleRate", WavCodec.SAMPLE_RATE),
                            peaks = WavCodec.computePeaks(pcm, 160),
                            colorHex = cj.optLong("colorHex", TRACK_PALETTE[i % TRACK_PALETTE.size]),
                            gain = cj.optDouble("gain", 1.0).toFloat(),
                            fadeInSec = cj.optDouble("fadeInSec", 0.0).toFloat(),
                            fadeOutSec = cj.optDouble("fadeOutSec", 0.0).toFloat(),
                            transposeSemitones = cj.optInt("transposeSemitones", 0),
                            reversed = cj.optBoolean("reversed", false),
                            stretchRatio = cj.optDouble("stretchRatio", 1.0).toFloat().coerceIn(0.4f, 3.0f)
                        )
                    )
                }

                val volPts = parsePoints(tj.optJSONArray("volumePoints"))
                val panPts = parsePoints(tj.optJSONArray("panPoints"))
                val routing = runCatching { RoutingBus.valueOf(tj.optString("routing", "MST")) }.getOrDefault(RoutingBus.MST)
                val role = runCatching { TrackRole.valueOf(tj.optString("role", "AUTO")) }.getOrDefault(TrackRole.AUTO)
                val gtScale = runCatching { MusicalScale.valueOf(tj.optString("gtScale", "MAJOR")) }.getOrDefault(MusicalScale.MAJOR)

                tracks.add(
                    StudioTrack(
                        id = tj.getString("id"),
                        name = tj.optString("name", "Track ${i + 1}"),
                        colorHex = tj.optLong("colorHex", TRACK_PALETTE[i % TRACK_PALETTE.size]),
                        volume = tj.optDouble("volume", 0.80).toFloat(),
                        pan = tj.optDouble("pan", 0.0).toFloat(),
                        sendReverb = tj.optDouble("sendReverb", 0.14).toFloat(),
                        sendDelay = tj.optDouble("sendDelay", 0.10).toFloat(),
                        muted = tj.optBoolean("muted", false),
                        solo = tj.optBoolean("solo", false),
                        armed = tj.optBoolean("armed", false),
                        monitor = false, // Always start with monitor off to prevent feedback blast on reopen
                        routing = routing,
                        role = role,
                        clips = clips,
                        volumePoints = volPts,
                        panPoints = panPts,
                        fx = if (tj.has("fxChain")) {
                            FxStateCodec.decodeTrackFx(tj.optJSONObject("fxChain"))
                        } else {
                            // Backward-compatible migration for older saved projects
                            TrackFxChain(
                                grandTune = GrandTuneParams(
                                    enabled = tj.optBoolean("gtEnabled", false),
                                    rootNote = tj.optInt("gtRoot", 7).coerceIn(0, 11),
                                    scale = gtScale,
                                    retuneTimeMs = tj.optDouble("gtRetune", 25.0).toFloat(),
                                    retuneAmount = tj.optDouble("gtAmount", 1.0).toFloat(),
                                    enabledNotes = gtScale.intervals
                                ),
                                compressor = CompressorParams(enabled = tj.optBoolean("compEnabled", false)),
                                peq2 = Peq2Params(enabled = tj.optBoolean("eqEnabled", false)),
                                stereoReverb = StereoReverbParams(enabled = tj.optBoolean("revEnabled", false)),
                                pingPongDelay = PingPongDelayParams(enabled = tj.optBoolean("dlyEnabled", false)),
                                vocalHarmonizer2 = VocalHarmonizer2Params(enabled = tj.optBoolean("h2Enabled", false))
                            )
                        }
                    )
                )
            }
            val profile = runCatching { MasterProfile.valueOf(obj.optString("masterProfile", "UNIVERSAL")) }
                .getOrDefault(MasterProfile.UNIVERSAL)
            val savedMaster = if (obj.has("master")) FxStateCodec.decodeMaster(obj.optJSONObject("master"))
                else MasterParams(gain = obj.optDouble("masterGain", 0.85).toFloat())
            val savedSendRev = if (obj.has("sendReverb")) FxStateCodec.decodeReverb(obj.optJSONObject("sendReverb"))
                else StereoReverbParams(enabled = true, roomSize = 0.65f, mix = 1.0f)
            val savedSendDly = if (obj.has("sendDelay")) FxStateCodec.decodeDelay(obj.optJSONObject("sendDelay"))
                else PingPongDelayParams(enabled = true, timeMs = 375f, feedback = 0.44f, mix = 1.0f)
            val savedSelFx = runCatching { FxType.valueOf(obj.optString("selectedFx", FxType.COMPRESSOR.name)) }
                .getOrDefault(FxType.COMPRESSOR)

            val savedEngineVer = obj.optInt("audioEngineVersion", 0)
            val migratedLowLatency = if (savedEngineVer < 33) false else obj.optBoolean("lowLatencyMode", false)
            val migratedBuffer = if (savedEngineVer < 33) {
                obj.optInt("bufferSize", 512).coerceIn(512, 2048)
            } else {
                obj.optInt("bufferSize", 512).coerceIn(256, 2048)
            }

            val rawOffset = obj.optDouble("latencyOffsetMs", 0.0).toFloat()
            val migratedOffset = if (savedEngineVer < 36 && rawOffset > 0.5f && rawOffset <= 120f) 0f else rawOffset.coerceIn(-150f, 150f)

            setLastProjectId(context, id)
            LoadedProject(
                id = id,
                name = obj.optString("name", "My Session"),
                bpm = obj.optInt("bpm", 116).coerceIn(50, 220),
                playheadSec = obj.optDouble("playheadSec", 0.0).coerceAtLeast(0.0),
                loopEnabled = obj.optBoolean("loopEnabled", true),
                loopStartSec = obj.optDouble("loopStartSec", 0.0).coerceAtLeast(0.0),
                loopEndSec = obj.optDouble("loopEndSec", 8.0).coerceAtLeast(1.0),
                selectedTrackId = obj.optString("selectedTrackId", tracks.firstOrNull()?.id.orEmpty()),
                metronomeEnabled = obj.optBoolean("metronomeEnabled", false),
                metronomeInRecord = obj.optBoolean("metronomeInRecord", false),
                directMonitorBypassFx = obj.optBoolean("directMonitorBypassFx", false),
                latencyOffsetMs = migratedOffset,
                masterGain = savedMaster.gain,
                master = savedMaster,
                sendReverb = savedSendRev,
                sendDelay = savedSendDly,
                selectedFx = savedSelFx,
                lowLatencyMode = migratedLowLatency,
                bufferSize = migratedBuffer,
                masterProfile = profile,
                tracks = tracks
            )
        } catch (_: Throwable) { null }
    }

    private fun parsePoints(arr: JSONArray?): List<AutomationPoint> {
        if (arr == null) return emptyList()
        val list = mutableListOf<AutomationPoint>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(AutomationPoint(o.optDouble("t", 0.0), o.optDouble("v", 0.8).toFloat()))
        }
        return list.sortedBy { it.timeSec }
    }

    private fun writeMonoPcm16(file: File, samples: FloatArray) {
        FileOutputStream(file).use { out ->
            val chunk = 4096
            val buf = ByteBuffer.allocate(chunk * 2).order(ByteOrder.LITTLE_ENDIAN)
            var off = 0
            while (off < samples.size) {
                val n = min(chunk, samples.size - off)
                buf.clear()
                for (i in 0 until n) {
                    val s = (samples[off + i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                    buf.putShort(s)
                }
                out.write(buf.array(), 0, n * 2)
                off += n
            }
        }
    }

    private fun readMonoPcm16(file: File): FloatArray {
        val maxBytes = 64L * 1024L * 1024L
        val lenBytes = file.length().coerceIn(0L, maxBytes).toInt()
        val count = lenBytes / 2
        if (count == 0) return FloatArray(0)
        val bytes = ByteArray(count * 2)
        FileInputStream(file).use { inp ->
            var read = 0
            while (read < bytes.size) {
                val r = inp.read(bytes, read, bytes.size - read)
                if (r <= 0) break
                read += r
            }
        }
        val shortBuf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return FloatArray(count) { i -> shortBuf.get(i) / 32768f }
    }
}
