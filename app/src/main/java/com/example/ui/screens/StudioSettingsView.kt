package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.components.HorizontalGrooveSlider
import com.example.ui.theme.*

/**
 * Full-screen Audio Evolution Mobile Studio Settings Panel combining best-in-class
 * Cubasis & Audio Evolution controls: real Hardware Audio I/O routing, Sample Rate / Buffer,
 * Round-Trip Acoustic Latency Calibration, Count-In, DC/Soft-Clip safety, and Smart Studio tools.
 */
@Composable
fun StudioSettingsView(
    state: StudioUiState,
    onSelectTab: (Int) -> Unit,
    onUpdateSettings: (restartEngine: Boolean, (AudioIoSettings) -> AudioIoSettings) -> Unit,
    onRefreshDevices: () -> Unit,
    onRunCalibration: () -> Unit,
    onPlayTestPulse: () -> Unit,
    onRunAutoMix: () -> Unit,
    onRunAutoMaster: (MasterProfile) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)
    val io = state.audioSettings
    val tabs = listOf(
        "Audio I/O" to Icons.Filled.SettingsInputComponent,
        "Calibration" to Icons.Filled.Speed,
        "Recording" to Icons.Filled.FiberManualRecord,
        "Smart Studio" to Icons.Filled.AutoAwesome
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))
    ) {
        // Slim Audio Evolution Header Bar (40dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(Color(0xFF242424))
                .border(1.dp, BevelDark)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Settings, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(18.dp))
            Text(
                text = "STUDIO SETUP",
                style = MaterialTheme.typography.titleSmall,
                color = AccentAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "${io.sampleRate / 1000.0} kHz • ${io.bufferSize} smp • ${String.format("%.1f", io.estimatedBufferMs)} ms",
                style = MaterialTheme.typography.labelSmall,
                color = LcdText,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF333333))
                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                    .clickable(onClick = onRefreshDevices)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh Audio Devices", tint = AccentAmber, modifier = Modifier.size(14.dp))
                    Text("Scan I/O", fontSize = 9.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF333333))
                    .border(1.dp, Color(0xFF141414), RoundedCornerShape(3.dp))
                    .clickable(onClick = onClose)
                    .testTag("settings_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close Setup", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
        }

        // Main Split: Left Section Rail + Right Scrollable Settings Body
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .width(136.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF212121))
                    .border(1.dp, BevelDark)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                tabs.forEachIndexed { idx, (label, icon) ->
                    val sel = state.settingsTab == idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) AccentAmber else Color(0xFF2B2B2B))
                            .border(1.dp, if (sel) Color(0xFFFFCA8A) else Color(0xFF141414), RoundedCornerShape(4.dp))
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = 8.dp)
                            .testTag("settings_tab_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, contentDescription = label, tint = if (sel) ChassisDeep else AccentAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) ChassisDeep else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (state.settingsTab) {
                    0 -> AudioIoTab(io, state.availableInputs, state.availableOutputs, state.meters.inputPeak, onUpdateSettings)
                    1 -> CalibrationTab(io, state.isCalibrating, state.lastCalibrationResult, onUpdateSettings, onRunCalibration, onPlayTestPulse)
                    2 -> RecordingTimingTab(io, onUpdateSettings)
                    else -> SmartStudioTab(io, state.tracks.size, state.activeMasterProfile, onUpdateSettings, onRunAutoMix, onRunAutoMaster)
                }
            }
        }
    }
}

@Composable
private fun AudioIoTab(
    io: AudioIoSettings,
    inputs: List<AudioDeviceOption>,
    outputs: List<AudioDeviceOption>,
    inputPeak: Float,
    onUpdate: (Boolean, (AudioIoSettings) -> AudioIoSettings) -> Unit
) {
    SettingsCard("INPUT DEVICE (MICROPHONE / USB / HEADSET)") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            inputs.forEach { dev ->
                OptionChip(
                    label = "${dev.typeLabel}: ${dev.label}",
                    selected = io.inputDeviceId == dev.id,
                    onClick = { onUpdate(true) { it.copy(inputDeviceId = dev.id) } }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Input Gain", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(70.dp))
            HorizontalGrooveSlider(
                value = io.inputGainDb,
                valueRange = -12f..18f,
                onValueChange = { g -> onUpdate(false) { it.copy(inputGainDb = g) } },
                modifier = Modifier.weight(1f)
            )
            Text(String.format("%+.1f dB", io.inputGainDb), fontSize = 10.sp, color = LcdText, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp))
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Input Meter", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(70.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF141414))
                    .border(1.dp, Color(0xFF3D3D3D), RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(inputPeak.coerceIn(0f, 1f))
                        .background(if (inputPeak > 0.88f) AccentRed else AccentGreen)
                )
            }
            Text(if (inputPeak > 0.88f) "CLIP" else "OK", fontSize = 9.sp, color = if (inputPeak > 0.88f) AccentRed else AccentGreen, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp))
        }
    }

    SettingsCard("OUTPUT DEVICE (SPEAKER / HEADPHONES / USB DAC)") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            outputs.forEach { dev ->
                OptionChip(
                    label = "${dev.typeLabel}: ${dev.label}",
                    selected = io.outputDeviceId == dev.id,
                    onClick = { onUpdate(true) { it.copy(outputDeviceId = dev.id) } }
                )
            }
        }
    }

    SettingsCard("AUDIO ENGINE & LATENCY (ANDROID 13 OPTIMIZED)") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Buffer Size (512 = Best Clean Monitor, 1024-2048 = Extra Safe)", fontSize = 9.5.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(256, 512, 1024, 2048).forEach { bs ->
                        OptionChip("$bs", io.bufferSize == bs) {
                            onUpdate(true) { it.copy(bufferSize = bs) }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sample Rate", fontSize = 9.5.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(44100 to "44.1 kHz", 48000 to "48 kHz").forEach { (sr, lbl) ->
                        OptionChip(lbl, io.sampleRate == sr) {
                            onUpdate(true) { it.copy(sampleRate = sr) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Capture Source (Use Standard Mic if crackling)", fontSize = 9.5.sp, color = TextMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AudioSourceMode.entries.forEach { mode ->
                OptionChip(mode.label, io.audioSource == mode) {
                    onUpdate(true) { it.copy(audioSource = mode) }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        ToggleRow("FastMixer Experimental Mode", "OFF = Zero-Crackle Studio PCM16 (Recommended for Android 13)", io.lowLatencyMode) {
            onUpdate(true) { it.copy(lowLatencyMode = !it.lowLatencyMode) }
        }
        ToggleRow("Software Input Monitoring", "n-Track style live monitor (heavy FX like Denoiser add latency)", io.softwareMonitoring) {
            onUpdate(false) { it.copy(softwareMonitoring = !it.softwareMonitoring) }
        }
        ToggleRow("Direct Monitor Bypass (Empty Tracks)", "Active FX & Sends always run live even if ON", io.directMonitorBypassFx) {
            onUpdate(false) { it.copy(directMonitorBypassFx = !it.directMonitorBypassFx) }
        }
    }
}

@Composable
private fun CalibrationTab(
    io: AudioIoSettings,
    isCalibrating: Boolean,
    lastResult: String?,
    onUpdate: (Boolean, (AudioIoSettings) -> AudioIoSettings) -> Unit,
    onRunCalibration: () -> Unit,
    onPlayTestPulse: () -> Unit
) {
    SettingsCard("ROUND-TRIP LATENCY CALIBRATION (CUBASIS / AUDIO EVOLUTION)") {
        Text(
            text = "Weka sauti ya simu juu kidogo bila kelele (au karibisha headphones na mic), kisha bonyeza Run Calibration ili app ipime kuchelewa kwa sauti na kurekebisha rekodi zako ziendane na beat.",
            fontSize = 10.5.sp,
            color = TextSecondary,
            lineHeight = 14.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isCalibrating) Color(0xFF3A3A3A) else AccentAmber)
                    .border(1.dp, Color(0xFFFFCA8A), RoundedCornerShape(4.dp))
                    .clickable(enabled = !isCalibrating, onClick = onRunCalibration)
                    .padding(horizontal = 16.dp)
                    .testTag("run_calibration_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isCalibrating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AccentAmber)
                        Text("CALIBRATING...", fontSize = 11.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = ChassisDeep, modifier = Modifier.size(17.dp))
                        Text("RUN AUTO CALIBRATION", fontSize = 11.sp, color = ChassisDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF333333))
                    .border(1.dp, Color(0xFF4F4F4F), RoundedCornerShape(4.dp))
                    .clickable(onClick = onPlayTestPulse)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("TEST PULSE", fontSize = 10.5.sp, color = AccentGreen, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LcdScreenBg)
                .border(1.dp, Color(0xFF3D3D3D))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lastResult ?: "Current Offset Ready — recorded takes shift automatically",
                fontSize = 10.sp,
                color = LcdText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${String.format("%.1f", io.latencyOffsetMs)} ms",
                fontSize = 13.sp,
                color = AccentAmber,
                fontWeight = FontWeight.Bold
            )
        }
    }

    SettingsCard("MANUAL VOCAL TIMING ALIGN") {
        Text(
            text = "0 ms = inalingana na beat. (+) inasogeza sauti nyuma/mapema, (-) inachelewesha kidogo kama inawahi mbele ya beat.",
            fontSize = 9.5.sp,
            color = TextMuted
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Offset", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(50.dp))
            HorizontalGrooveSlider(
                value = io.latencyOffsetMs.coerceIn(-150f, 150f),
                valueRange = -150f..150f,
                onValueChange = { ms -> onUpdate(false) { it.copy(latencyOffsetMs = ms) } },
                modifier = Modifier.weight(1f)
            )
            Text(String.format("%+.0f ms", io.latencyOffsetMs), fontSize = 10.5.sp, color = LcdText, fontWeight = FontWeight.Bold, modifier = Modifier.width(58.dp))
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(-30f to "Later (-30ms)", 0f to "On Beat (0ms)", 18f to "Wired (18ms)", 42f to "Mic (42ms)", 95f to "Headset (95ms)").forEach { (ms, lbl) ->
                OptionChip(lbl, kotlin.math.abs(io.latencyOffsetMs - ms) < 2f) {
                    onUpdate(false) { it.copy(latencyOffsetMs = ms) }
                }
            }
        }
    }
}

@Composable
private fun RecordingTimingTab(
    io: AudioIoSettings,
    onUpdate: (Boolean, (AudioIoSettings) -> AudioIoSettings) -> Unit
) {
    SettingsCard("RECORDING COUNT-IN & METRONOME") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pre-roll Count-In", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(105.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CountInBars.entries.forEach { ci ->
                    OptionChip(ci.label, io.countInBars == ci) {
                        onUpdate(false) { it.copy(countInBars = ci) }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Click Volume", fontSize = 10.sp, color = TextSecondary, modifier = Modifier.width(105.dp))
            HorizontalGrooveSlider(
                value = io.metronomeVolume,
                valueRange = 0f..0.75f,
                onValueChange = { v -> onUpdate(false) { it.copy(metronomeVolume = v) } },
                modifier = Modifier.weight(1f)
            )
            Text("${(io.metronomeVolume * 133).toInt()}%", fontSize = 10.sp, color = LcdText, modifier = Modifier.width(44.dp))
        }
        ToggleRow("Metronome During Record", "Keep click playing automatically when recording", io.metronomeInRecord) {
            onUpdate(false) { it.copy(metronomeInRecord = !it.metronomeInRecord) }
        }
    }

    SettingsCard("TIMELINE & RECORDING PROTECTION") {
        ToggleRow("Auto-Loop Playback", "Loop back smoothly at end of song", io.autoLoop) {
            onUpdate(false) { it.copy(autoLoop = !it.autoLoop) }
        }
        ToggleRow("Snap Clips to Grid", "Align dragged clips tightly to 16th-note beat grid", io.snapToGrid) {
            onUpdate(false) { it.copy(snapToGrid = !it.snapToGrid) }
        }
        ToggleRow("DC Offset Removal", "High-pass sub-18Hz rumble from phone microphone", io.dcOffsetRemoval) {
            onUpdate(false) { it.copy(dcOffsetRemoval = !it.dcOffsetRemoval) }
        }
        ToggleRow("Soft-Clip Limiter Protection", "Prevents harsh digital distortion on loud vocals", io.softClipProtection) {
            onUpdate(false) { it.copy(softClipProtection = !it.softClipProtection) }
        }
    }
}

@Composable
private fun SmartStudioTab(
    io: AudioIoSettings,
    trackCount: Int,
    activeProfile: MasterProfile,
    onUpdate: (Boolean, (AudioIoSettings) -> AudioIoSettings) -> Unit,
    onRunAutoMix: () -> Unit,
    onRunAutoMaster: (MasterProfile) -> Unit
) {
    SettingsCard("ONE-TAP SMART MIX & MASTER") {
        Text(
            text = "Auto Mix (Voloco-style) balances levels, panning, vocal EQ, compression & de-esser automatically. Auto Master (BandLab-style) tunes Master 4-band EQ, limiter & width.",
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AccentAmber)
                    .clickable(onClick = onRunAutoMix)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("RUN AUTO MIX", fontSize = 10.5.sp, color = ChassisDeep, fontWeight = FontWeight.Bold)
            }
            MasterProfile.entries.forEach { prof ->
                OptionChip("Master: ${prof.label}", activeProfile == prof) {
                    onRunAutoMaster(prof)
                }
            }
        }
    }

    SettingsCard("ANDROID 13 ENGINE & PERFORMANCE") {
        ToggleRow("Idle Power Saver", "Sleeps audio DSP when stopped for cool battery", io.idlePowerSaver) {
            onUpdate(false) { it.copy(idlePowerSaver = !it.idlePowerSaver) }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LcdScreenBg)
                .border(1.dp, Color(0xFF3D3D3D))
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Thread: URGENT_AUDIO", fontSize = 9.5.sp, color = LcdText)
            Text("Tracks: $trackCount", fontSize = 9.5.sp, color = LcdText)
            Text("OS: Android API ${Build.VERSION.SDK_INT}", fontSize = 9.5.sp, color = AccentAmber)
            Text("Est: ${String.format("%.1f", io.estimatedBufferMs)} ms", fontSize = 9.5.sp, color = LcdText)
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF242424))
            .border(1.dp, Color(0xFF3D3D3D), RoundedCornerShape(4.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, fontSize = 9.5.sp, color = AccentAmber, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) AccentAmber else Color(0xFF333333))
            .border(1.dp, if (selected) Color(0xFFFFCA8A) else Color(0xFF141414), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) ChassisDeep else TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF2B2B2B))
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 10.5.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 8.5.sp, color = TextMuted)
        }
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (checked) AccentAmber else Color(0xFF1A1A1A))
                .border(1.dp, if (checked) Color(0xFFFFCA8A) else Color(0xFF4F4F4F), RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (checked) ChassisDeep else TextMuted
            )
        }
    }
}
