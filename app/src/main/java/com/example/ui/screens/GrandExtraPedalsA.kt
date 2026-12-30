package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.*
import com.example.ui.theme.JetBrainsMonoFont
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

// Extra rich matte pedal palettes for the remaining v3.5 effects
object GrandExtraPalettes {
    val Violet = PedalPalette(
        top = Color(0xFF9C5DE8), main = Color(0xFF7B3EC8), deep = Color(0xFF5A2899),
        ink = Color.White, accentSoft = Color(0xFFE0C7FF), lightInkOnBody = true
    )
    val Copper = PedalPalette(
        top = Color(0xFFE66B2C), main = Color(0xFFC44F16), deep = Color(0xFF91350A),
        ink = Color.White, accentSoft = Color(0xFFFFC8AD), lightInkOnBody = true
    )
    val Sepia = PedalPalette(
        top = Color(0xFFC98C3D), main = Color(0xFFA46C22), deep = Color(0xFF7B4E12),
        ink = Color.White, accentSoft = Color(0xFFFFDFB0), lightInkOnBody = true
    )
    val Mint = PedalPalette(
        top = Color(0xFF2EB392), main = Color(0xFF1A8F72), deep = Color(0xFF116A54),
        ink = Color.White, accentSoft = Color(0xFFB3FFE8), lightInkOnBody = true
    )
    val Gold = PedalPalette(
        top = Color(0xFFF0BA26), main = Color(0xFFD49810), deep = Color(0xFFA37208),
        ink = Color(0xFF231B0E), accentSoft = Color(0xFFFFF3C4), lightInkOnBody = false
    )
    val Ocean = PedalPalette(
        top = Color(0xFF24A1DF), main = Color(0xFF1280B8), deep = Color(0xFF0B5D87),
        ink = Color.White, accentSoft = Color(0xFFB3E8FF), lightInkOnBody = true
    )
    val Coral = PedalPalette(
        top = Color(0xFFE85A7F), main = Color(0xFFC73D63), deep = Color(0xFF942646),
        ink = Color.White, accentSoft = Color(0xFFFFC2D2), lightInkOnBody = true
    )
}

@Composable
internal fun ExtraPedalPill(text: String, active: Boolean, darkTextOnLight: Boolean = false, onClick: () -> Unit) {
    val activeBg = Color(0xFF1C2026)
    val borderCol = if (active) Color.White else if (darkTextOnLight) Color.Black.copy(0.35f) else Color.White.copy(0.35f)
    val textCol = if (active) Color.White else if (darkTextOnLight) Color(0xFF231B0E) else Color.White.copy(0.90f)
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeBg else Color.Black.copy(if (darkTextOnLight) 0.14f else 0.24f))
            .border(0.8.dp, borderCol, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = JetBrainsMonoFont, fontSize = 6.6.sp, fontWeight = FontWeight.Bold, color = textCol, maxLines = 1)
    }
}

internal fun extraFreqText(hz: Float): String =
    if (hz >= 1000f) String.format("%.1fk", hz / 1000f) else "${hz.roundToInt()} Hz"

internal fun extraLogNorm(v: Float, lo: Float, hi: Float): Float =
    (log10(v.coerceIn(lo, hi) / lo) / log10(hi / lo)).coerceIn(0f, 1f)

internal fun extraFromLogNorm(n: Float, lo: Float, hi: Float): Float =
    (lo * (hi / lo).pow(n.coerceIn(0f, 1f))).coerceIn(lo, hi)

internal fun pctText(v: Float): String = "${(v * 100f).roundToInt()}%"
internal fun dbTextSigned(v: Float): String = String.format("%+.1f dB", v)

// ── VOCAL & HARMONY PEDALS ──
@Composable
fun VocalTuneLitePedal(p: VocalTuneLiteParams, trackName: String, peak: Float, onUpdate: (VocalTuneLiteParams) -> Unit, onAutoDetectKey: () -> Unit) {
    val keyLabel = NOTE_NAMES.getOrElse(p.rootNote) { "C" }
    GrandBoutiquePedalFaceplate(
        title = "Grand Tune Plus", subtitle = "PITCH LOCK", badgeLine = "$keyLabel ${p.scale.label.uppercase()} • FAST",
        trackName = trackName, palette = GrandPedalPalettes.TuneBlue, enabled = p.enabled,
        heroLabel = "CORRECTION", heroValueText = pctText(p.amount), heroNorm = p.amount.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(amount = it)) },
        secondaryKnobs = emptyList(), mix = p.amount, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Hard Tune") { onUpdate(p.copy(amount = 1f)) },
            PedalPresetEntry("Natural Pop") { onUpdate(p.copy(amount = 0.72f)) },
            PedalPresetEntry("Gentle") { onUpdate(p.copy(amount = 0.42f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.TUNE_CURVE, visualParamA = p.amount, visualParamB = 0.8f,
        extraLeftContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ExtraPedalPill("KEY:$keyLabel", true) { onUpdate(p.copy(rootNote = (p.rootNote + 1) % NOTE_NAMES.size)) }
                ExtraPedalPill(p.scale.label.take(6).uppercase(), false) {
                    val s = MusicalScale.entries
                    onUpdate(p.copy(scale = s[(s.indexOf(p.scale) + 1) % s.size]))
                }
                ExtraPedalPill("AUTO", false) { onAutoDetectKey() }
            }
        },
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun GrandHarmonizerPedal(p: GrandHarmonizerParams, trackName: String, peak: Float, onUpdate: (GrandHarmonizerParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Harmonizer", subtitle = "4-VOICE CHOIR", badgeLine = "STEREO • FORMANT",
        trackName = trackName, palette = GrandExtraPalettes.Violet, enabled = p.enabled,
        heroLabel = "FORMANT", heroValueText = String.format("%+.0f%%", p.formantShift * 100f),
        heroNorm = ((p.formantShift + 1f) * 0.5f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-100", 0.25f to "-50", 0.5f to "0", 0.75f to "+50", 1f to "+100"),
        onHeroNormChange = { onUpdate(p.copy(formantShift = (it * 2f - 1f).coerceIn(-1f, 1f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("SPREAD", pctText(p.spread), p.spread.coerceIn(0f, 1f)) { onUpdate(p.copy(spread = it)) },
            PedalMiniKnobSpec("V1 SEMI", "${if (p.voice1Semi >= 0) "+" else ""}${p.voice1Semi}", ((p.voice1Semi + 12) / 24f).coerceIn(0f, 1f)) {
                onUpdate(p.copy(voice1Semi = (it * 24f - 12f).roundToInt()))
            },
            PedalMiniKnobSpec("V2 SEMI", "${if (p.voice2Semi >= 0) "+" else ""}${p.voice2Semi}", ((p.voice2Semi + 12) / 24f).coerceIn(0f, 1f)) {
                onUpdate(p.copy(voice2Semi = (it * 24f - 12f).roundToInt()))
            }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Wide Choir") { onUpdate(p.copy(voice1Semi = 4, voice2Semi = 7, formantShift = 0.25f, spread = 0.85f, mix = 0.42f)) },
            PedalPresetEntry("Octave Stack") { onUpdate(p.copy(voice1Semi = -12, voice2Semi = 12, formantShift = 0f, spread = 0.90f, mix = 0.36f)) },
            PedalPresetEntry("Tight Double") { onUpdate(p.copy(voice1Semi = 3, voice2Semi = 7, formantShift = 0.1f, spread = 0.55f, mix = 0.26f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = p.spread, visualParamB = p.mix,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun VocalHarmonizerPedal(p: HarmonizerParams, trackName: String, peak: Float, onUpdate: (HarmonizerParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Vocal Harmonics", subtitle = "HARMONY STACK", badgeLine = "DUAL INTERVAL • WIDE",
        trackName = trackName, palette = GrandExtraPalettes.Violet, enabled = p.enabled,
        heroLabel = "SPREAD", heroValueText = pctText(p.spread), heroNorm = p.spread.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(spread = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("VOICE 1", "${if (p.interval1 >= 0) "+" else ""}${p.interval1.roundToInt()} st", ((p.interval1 + 12f) / 24f).coerceIn(0f, 1f)) {
                onUpdate(p.copy(interval1 = (it * 24f - 12f).roundToInt().toFloat()))
            },
            PedalMiniKnobSpec("VOICE 2", "${if (p.interval2 >= 0) "+" else ""}${p.interval2.roundToInt()} st", ((p.interval2 + 12f) / 24f).coerceIn(0f, 1f)) {
                onUpdate(p.copy(interval2 = (it * 24f - 12f).roundToInt().toFloat()))
            }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Major 3rd+5th") { onUpdate(p.copy(interval1 = 4f, interval2 = 7f, spread = 0.70f, mix = 0.35f)) },
            PedalPresetEntry("Minor 3rd+5th") { onUpdate(p.copy(interval1 = 3f, interval2 = 7f, spread = 0.70f, mix = 0.35f)) },
            PedalPresetEntry("Octaves") { onUpdate(p.copy(interval1 = -12f, interval2 = 12f, spread = 0.85f, mix = 0.30f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = p.spread, visualParamB = p.mix,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun VocalHarmonizer2Pedal(p: VocalHarmonizer2Params, trackName: String, peak: Float, onUpdate: (VocalHarmonizer2Params) -> Unit) {
    val wetNorm = ((p.wetDb + 18f) / 24f).coerceIn(0f, 1f)
    GrandBoutiquePedalFaceplate(
        title = "Back Vocal FX", subtitle = "CHOIR STACK", badgeLine = "BACKING VOICES • STEREO",
        trackName = trackName, palette = GrandExtraPalettes.Ocean, enabled = p.enabled,
        heroLabel = "SPREAD", heroValueText = pctText(p.spread), heroNorm = p.spread.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(spread = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("DRY", dbTextSigned(p.dryDb), ((p.dryDb + 18f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(dryDb = it * 24f - 18f)) },
            PedalMiniKnobSpec("WET", dbTextSigned(p.wetDb), wetNorm) { onUpdate(p.copy(wetDb = it * 24f - 18f)) }
        ),
        mix = wetNorm, onMix = { onUpdate(p.copy(wetDb = it * 24f - 18f)) },
        presets = listOf(
            PedalPresetEntry("Wide Hook") { onUpdate(p.copy(dryDb = 0f, wetDb = -3f, spread = 0.85f)) },
            PedalPresetEntry("Subtle Back") { onUpdate(p.copy(dryDb = 0f, wetDb = -7f, spread = 0.60f)) },
            PedalPresetEntry("Full Choir") { onUpdate(p.copy(dryDb = -2f, wetDb = 0f, spread = 1f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.CHORUS_WAVE, visualParamA = p.spread, visualParamB = wetNorm,
        extraLeftContent = { ExtraPedalPill(if (p.autoKey) "AUTO KEY ON" else "AUTO KEY OFF", p.autoKey) { onUpdate(p.copy(autoKey = !p.autoKey)) } },
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

// ── SPACE & DELAY PEDALS ──
@Composable
fun Reeverb2Pedal(p: Reeverb2Params, trackName: String, peak: Float, onUpdate: (Reeverb2Params) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Studio ReeVerb 2", subtitle = "SCULPTED ROOM", badgeLine = "H.CUT / L.CUT • STEREO",
        trackName = trackName, palette = GrandPedalPalettes.ReverbMagenta, enabled = p.enabled,
        heroLabel = "DECAY", heroValueText = String.format("%.1f s", 0.3f + p.decay * 5.7f), heroNorm = p.decay.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0.3", 0.25f to "1.7", 0.5f to "3.1", 0.75f to "4.6", 1f to "6.0"),
        onHeroNormChange = { onUpdate(p.copy(decay = it.coerceIn(0.05f, 0.98f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("PRE-DLY", "${p.preDelayMs.roundToInt()} ms", (p.preDelayMs / 150f).coerceIn(0f, 1f)) { onUpdate(p.copy(preDelayMs = it * 150f)) },
            PedalMiniKnobSpec("SIZE", pctText(p.size), p.size.coerceIn(0f, 1f)) { onUpdate(p.copy(size = it)) },
            PedalMiniKnobSpec("DAMP", pctText(p.damping), p.damping.coerceIn(0f, 1f)) { onUpdate(p.copy(damping = it)) },
            PedalMiniKnobSpec("HIGH CUT", extraFreqText(p.highCutHz), extraLogNorm(p.highCutHz, 1200f, 18000f)) { onUpdate(p.copy(highCutHz = extraFromLogNorm(it, 1200f, 18000f))) }
        ),
        mix = p.wet, onMix = { onUpdate(p.copy(wet = it)) },
        presets = listOf(
            PedalPresetEntry("Vocal Plate") { onUpdate(p.copy(size = 0.65f, decay = 0.58f, damping = 0.42f, wet = 0.34f)) },
            PedalPresetEntry("Small Booth") { onUpdate(p.copy(size = 0.30f, decay = 0.22f, damping = 0.60f, wet = 0.18f)) },
            PedalPresetEntry("Cathedral") { onUpdate(p.copy(size = 0.95f, decay = 0.88f, damping = 0.28f, wet = 0.46f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.REVERB_RIPPLES, visualParamA = p.size, visualParamB = p.damping,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun DeReverbPedal(p: DeReverbParams, trackName: String, peak: Float, onUpdate: (DeReverbParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Diffusion", subtitle = "ROOM CUT", badgeLine = "TAIL CONTROL • CLEAN",
        trackName = trackName, palette = GrandExtraPalettes.Mint, enabled = p.enabled,
        heroLabel = "AMOUNT", heroValueText = pctText(p.amount), heroNorm = p.amount.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(amount = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("SENS", pctText(p.sensitivity), p.sensitivity.coerceIn(0f, 1f)) { onUpdate(p.copy(sensitivity = it)) },
            PedalMiniKnobSpec("TAIL", pctText(p.tailClamp), p.tailClamp.coerceIn(0f, 1f)) { onUpdate(p.copy(tailClamp = it)) }
        ),
        mix = p.amount, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Tight Dry") { onUpdate(p.copy(amount = 0.70f, sensitivity = 0.65f, tailClamp = 0.72f)) },
            PedalPresetEntry("Soft Tame") { onUpdate(p.copy(amount = 0.40f, sensitivity = 0.50f, tailClamp = 0.45f)) },
            PedalPresetEntry("Studio Room") { onUpdate(p.copy(amount = 0.55f, sensitivity = 0.58f, tailClamp = 0.60f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.REVERB_RIPPLES, visualParamA = 1f - p.tailClamp, visualParamB = p.sensitivity,
        layoutMode = PedalLayoutMode.CYCLE_RACK,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun GrandDelayProPedal(p: GrandDelayParams, trackName: String, peak: Float, onUpdate: (GrandDelayParams) -> Unit) {
    val timeTxt = if (p.timeLMs >= 1000f) String.format("%.2f s", p.timeLMs / 1000f) else "${p.timeLMs.roundToInt()} ms"
    GrandBoutiquePedalFaceplate(
        title = "Grand Delay Pro", subtitle = "DUAL L/R TAPE", badgeLine = if (p.pingPong) "PING-PONG • DUCKED" else "STEREO • DUCKED",
        trackName = trackName, palette = GrandPedalPalettes.DelayTeal, enabled = p.enabled,
        heroLabel = "TIME", heroValueText = timeTxt, heroNorm = extraLogNorm(p.timeLMs, 40f, 1200f),
        heroScaleLabels = listOf(0f to "40", 0.25f to "95", 0.5f to "220", 0.75f to "510", 1f to "1.2s"),
        onHeroNormChange = { val v = extraFromLogNorm(it, 40f, 1200f); onUpdate(p.copy(timeLMs = v, timeRMs = v)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("FEEDBACK", pctText(p.feedback), (p.feedback / 0.9f).coerceIn(0f, 1f)) { onUpdate(p.copy(feedback = (it * 0.9f).coerceIn(0f, 0.9f))) },
            PedalMiniKnobSpec("MOD", pctText(p.modDepth), p.modDepth.coerceIn(0f, 1f)) { onUpdate(p.copy(modDepth = it)) },
            PedalMiniKnobSpec("DRIVE", pctText(p.drive), p.drive.coerceIn(0f, 1f)) { onUpdate(p.copy(drive = it)) },
            PedalMiniKnobSpec("DUCK", pctText(p.ducking), p.ducking.coerceIn(0f, 1f)) { onUpdate(p.copy(ducking = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Vocal Echo") { onUpdate(p.copy(timeLMs = 375f, timeRMs = 500f, feedback = 0.45f, modDepth = 0.25f, ducking = 0.40f, mix = 0.30f)) },
            PedalPresetEntry("Tape Slap") { onUpdate(p.copy(timeLMs = 115f, timeRMs = 135f, feedback = 0.24f, drive = 0.45f, mix = 0.24f)) },
            PedalPresetEntry("Space Dub") { onUpdate(p.copy(timeLMs = 520f, timeRMs = 690f, feedback = 0.70f, modDepth = 0.50f, mix = 0.42f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.DELAY_TAPS, visualParamA = extraLogNorm(p.timeLMs, 40f, 1200f), visualParamB = p.feedback,
        extraLeftContent = { ExtraPedalPill(if (p.pingPong) "PING-PONG" else "STEREO", p.pingPong) { onUpdate(p.copy(pingPong = !p.pingPong)) } },
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun HDelayPedal(p: HDelayParams, trackName: String, peak: Float, onUpdate: (HDelayParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "H-Delay Analog", subtitle = "HYBRID ECHO", badgeLine = if (p.pingPong) "PING-PONG • ANALOG" else "MONO • ANALOG",
        trackName = trackName, palette = GrandExtraPalettes.Copper, enabled = p.enabled,
        heroLabel = "DELAY TIME", heroValueText = "${p.timeMs.roundToInt()} ms", heroNorm = extraLogNorm(p.timeMs, 40f, 1200f),
        heroScaleLabels = listOf(0f to "40", 0.25f to "95", 0.5f to "220", 0.75f to "510", 1f to "1.2s"),
        onHeroNormChange = { onUpdate(p.copy(timeMs = extraFromLogNorm(it, 40f, 1200f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("FEEDBACK", pctText(p.feedback), (p.feedback / 0.9f).coerceIn(0f, 1f)) { onUpdate(p.copy(feedback = it * 0.9f)) },
            PedalMiniKnobSpec("ANALOG", pctText(p.analog), p.analog.coerceIn(0f, 1f)) { onUpdate(p.copy(analog = it)) },
            PedalMiniKnobSpec("MOD", pctText(p.modDepth), p.modDepth.coerceIn(0f, 1f)) { onUpdate(p.copy(modDepth = it)) },
            PedalMiniKnobSpec("HI CUT", extraFreqText(p.highCutHz), extraLogNorm(p.highCutHz, 1000f, 16000f)) { onUpdate(p.copy(highCutHz = extraFromLogNorm(it, 1000f, 16000f))) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Warm Analog") { onUpdate(p.copy(timeMs = 320f, feedback = 0.42f, analog = 0.60f, highCutHz = 5500f, mix = 0.30f)) },
            PedalPresetEntry("Slapback") { onUpdate(p.copy(timeMs = 110f, feedback = 0.18f, analog = 0.45f, mix = 0.24f)) },
            PedalPresetEntry("Wide Throw") { onUpdate(p.copy(timeMs = 480f, feedback = 0.62f, pingPong = true, mix = 0.38f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.DELAY_TAPS, visualParamA = extraLogNorm(p.timeMs, 40f, 1200f), visualParamB = p.feedback,
        extraLeftContent = { ExtraPedalPill(if (p.pingPong) "PING-PONG" else "STRAIGHT", p.pingPong) { onUpdate(p.copy(pingPong = !p.pingPong)) } },
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun StealthDelayPedal(p: StealthDelayParams, trackName: String, peak: Float, onUpdate: (StealthDelayParams) -> Unit) {
    val modes = listOf("NORM", "M/S", "PING")
    GrandBoutiquePedalFaceplate(
        title = "Grand Ping Pong", subtitle = "STEALTH DELAY", badgeLine = "${modes.getOrElse(p.mode) { "PING" }} • DIFFUSED",
        trackName = trackName, palette = GrandExtraPalettes.Gold, enabled = p.enabled,
        heroLabel = "TIME", heroValueText = "${p.timeMs.roundToInt()} ms", heroNorm = extraLogNorm(p.timeMs, 40f, 1200f),
        heroScaleLabels = listOf(0f to "40", 0.25f to "95", 0.5f to "220", 0.75f to "510", 1f to "1.2s"),
        onHeroNormChange = { onUpdate(p.copy(timeMs = extraFromLogNorm(it, 40f, 1200f))) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("FEEDBACK", pctText(p.feedback), (p.feedback / 0.9f).coerceIn(0f, 1f)) { onUpdate(p.copy(feedback = it * 0.9f)) },
            PedalMiniKnobSpec("WIDTH", pctText(p.width), p.width.coerceIn(0f, 1f)) { onUpdate(p.copy(width = it)) },
            PedalMiniKnobSpec("DUCK", pctText(p.ducking), p.ducking.coerceIn(0f, 1f)) { onUpdate(p.copy(ducking = it)) },
            PedalMiniKnobSpec("HI CUT", extraFreqText(p.highCutHz), extraLogNorm(p.highCutHz, 1200f, 16000f)) { onUpdate(p.copy(highCutHz = extraFromLogNorm(it, 1200f, 16000f))) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Wide Bounce") { onUpdate(p.copy(mode = 2, timeMs = 360f, feedback = 0.45f, width = 0.90f, mix = 0.34f)) },
            PedalPresetEntry("Mid-Side Echo") { onUpdate(p.copy(mode = 1, timeMs = 280f, feedback = 0.38f, ducking = 0.45f, mix = 0.28f)) },
            PedalPresetEntry("Long Tail") { onUpdate(p.copy(mode = 2, timeMs = 540f, feedback = 0.68f, mix = 0.40f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.DELAY_TAPS, visualParamA = extraLogNorm(p.timeMs, 40f, 1200f), visualParamB = p.feedback,
        extraLeftContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                modes.forEachIndexed { idx, lbl ->
                    ExtraPedalPill(lbl, p.mode == idx, darkTextOnLight = true) { onUpdate(p.copy(mode = idx)) }
                }
            }
        },
        layoutMode = PedalLayoutMode.TWIN_DIALS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

// ── EQ & TONE PEDALS ──
@Composable
fun Eq3BandPedal(p: ThreeBandEqParams, trackName: String, peak: Float, onUpdate: (ThreeBandEqParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Grand Bassy", subtitle = "3-BAND TONE", badgeLine = "SUB • MID • HIGH",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "LOW BASS", heroValueText = dbTextSigned(p.lowGainDb), heroNorm = ((p.lowGainDb + 12f) / 24f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-12", 0.25f to "-6", 0.5f to "0", 0.75f to "+6", 1f to "+12"),
        onHeroNormChange = { onUpdate(p.copy(lowGainDb = it * 24f - 12f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("MID", dbTextSigned(p.midGainDb), ((p.midGainDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(midGainDb = it * 24f - 12f)) },
            PedalMiniKnobSpec("MID FREQ", extraFreqText(p.midFreqHz), extraLogNorm(p.midFreqHz, 200f, 6000f)) { onUpdate(p.copy(midFreqHz = extraFromLogNorm(it, 200f, 6000f))) },
            PedalMiniKnobSpec("HIGH", dbTextSigned(p.highGainDb), ((p.highGainDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(highGainDb = it * 24f - 12f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Deep Sub") { onUpdate(p.copy(lowGainDb = 5.5f, midGainDb = -1.0f, highGainDb = 1.5f)) },
            PedalPresetEntry("Punchy") { onUpdate(p.copy(lowGainDb = 3.0f, midGainDb = 2.0f, highGainDb = 2.0f)) },
            PedalPresetEntry("Flat") { onUpdate(p.copy(lowGainDb = 0f, midGainDb = 0f, highGainDb = 0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = (p.lowGainDb + 12f) / 24f, visualParamB = (p.highGainDb + 12f) / 24f,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun Eq4BandPedal(p: FourBandEqParams, trackName: String, peak: Float, onUpdate: (FourBandEqParams) -> Unit) {
    val labels = listOf("LOW", "L-M", "H-M", "HI")
    var slot by remember { mutableIntStateOf(0) }
    val curG = when (slot) { 0 -> p.lowGainDb; 1 -> p.lowMidGainDb; 2 -> p.highMidGainDb; else -> p.highGainDb }
    fun setG(s: Int, v: Float) {
        val g = v.coerceIn(-12f, 12f)
        onUpdate(when (s) { 0 -> p.copy(lowGainDb = g); 1 -> p.copy(lowMidGainDb = g); 2 -> p.copy(highMidGainDb = g); else -> p.copy(highGainDb = g) })
    }
    GrandBoutiquePedalFaceplate(
        title = "4-Band EQ", subtitle = "SCULPTING EQ", badgeLine = "${labels[slot]} • MASTER TONE",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "${labels[slot]} GAIN", heroValueText = dbTextSigned(curG), heroNorm = ((curG + 12f) / 24f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-12", 0.25f to "-6", 0.5f to "0", 0.75f to "+6", 1f to "+12"),
        onHeroNormChange = { setG(slot, it * 24f - 12f) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW", dbTextSigned(p.lowGainDb), (p.lowGainDb + 12f) / 24f) { setG(0, it * 24f - 12f) },
            PedalMiniKnobSpec("L-MID", dbTextSigned(p.lowMidGainDb), (p.lowMidGainDb + 12f) / 24f) { setG(1, it * 24f - 12f) },
            PedalMiniKnobSpec("H-MID", dbTextSigned(p.highMidGainDb), (p.highMidGainDb + 12f) / 24f) { setG(2, it * 24f - 12f) },
            PedalMiniKnobSpec("HIGH", dbTextSigned(p.highGainDb), (p.highGainDb + 12f) / 24f) { setG(3, it * 24f - 12f) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Smile") { onUpdate(p.copy(lowGainDb = 2.5f, lowMidGainDb = -1.5f, highMidGainDb = 1.0f, highGainDb = 3.0f)) },
            PedalPresetEntry("Presence") { onUpdate(p.copy(lowGainDb = -1f, lowMidGainDb = -1.5f, highMidGainDb = 3.0f, highGainDb = 2.0f)) },
            PedalPresetEntry("Flat") { onUpdate(p.copy(lowGainDb = 0f, lowMidGainDb = 0f, highMidGainDb = 0f, highGainDb = 0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = (p.lowGainDb + 12f) / 24f, visualParamB = (p.highGainDb + 12f) / 24f,
        extraLeftContent = { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { labels.forEachIndexed { i, l -> ExtraPedalPill(l, slot == i) { slot = i } } } },
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        showHeroInFaders = false,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun DynamicEqPedal(p: DynamicEqParams, trackName: String, peak: Float, onUpdate: (DynamicEqParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Dynamic EQ", subtitle = "RESONANCE TAMER", badgeLine = "MID ${extraFreqText(p.midFreqHz)} • ADAPTIVE",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "MID THRESH", heroValueText = "${p.midThreshDb.roundToInt()} dB", heroNorm = ((p.midThreshDb + 42f) / 42f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-42", 0.25f to "-30", 0.5f to "-20", 0.75f to "-10", 1f to "0"),
        onHeroNormChange = { onUpdate(p.copy(midThreshDb = it * 42f - 42f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("FREQ", extraFreqText(p.midFreqHz), extraLogNorm(p.midFreqHz, 200f, 9000f)) { onUpdate(p.copy(midFreqHz = extraFromLogNorm(it, 200f, 9000f))) },
            PedalMiniKnobSpec("RANGE", dbTextSigned(p.midRangeDb), ((p.midRangeDb + 18f) / 18f).coerceIn(0f, 1f)) { onUpdate(p.copy(midRangeDb = it * 18f - 18f)) },
            PedalMiniKnobSpec("LOW", dbTextSigned(p.lowGainDb), ((p.lowGainDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(lowGainDb = it * 24f - 12f)) },
            PedalMiniKnobSpec("HIGH", dbTextSigned(p.highGainDb), ((p.highGainDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(highGainDb = it * 24f - 12f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Harsh Tamer") { onUpdate(p.copy(midFreqHz = 2800f, midThreshDb = -20f, midRangeDb = -6f, highGainDb = 1.5f)) },
            PedalPresetEntry("Boxy Cut") { onUpdate(p.copy(midFreqHz = 480f, midThreshDb = -18f, midRangeDb = -5f, lowGainDb = 0.5f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = (p.lowGainDb + 12f) / 24f, visualParamB = (p.highGainDb + 12f) / 24f,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun TuneEqPedal(p: TuneEqParams, trackName: String, peak: Float, onUpdate: (TuneEqParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Tune EQ", subtitle = "VOCAL SWEETENER", badgeLine = "HPF ${p.lowCutHz.roundToInt()} Hz • AIR",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "PRESENCE", heroValueText = dbTextSigned(p.presenceDb), heroNorm = ((p.presenceDb + 12f) / 24f).coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "-12", 0.25f to "-6", 0.5f to "0", 0.75f to "+6", 1f to "+12"),
        onHeroNormChange = { onUpdate(p.copy(presenceDb = it * 24f - 12f)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("LOW CUT", "${p.lowCutHz.roundToInt()} Hz", extraLogNorm(p.lowCutHz, 30f, 250f)) { onUpdate(p.copy(lowCutHz = extraFromLogNorm(it, 30f, 250f))) },
            PedalMiniKnobSpec("WARMTH", dbTextSigned(p.warmthDb), ((p.warmthDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(warmthDb = it * 24f - 12f)) },
            PedalMiniKnobSpec("AIR", dbTextSigned(p.airDb), ((p.airDb + 12f) / 24f).coerceIn(0f, 1f)) { onUpdate(p.copy(airDb = it * 24f - 12f)) }
        ),
        mix = 1f, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Pop Polish") { onUpdate(p.copy(lowCutHz = 100f, warmthDb = 1.5f, presenceDb = 2.8f, airDb = 3.0f)) },
            PedalPresetEntry("Warm Lead") { onUpdate(p.copy(lowCutHz = 80f, warmthDb = 3.0f, presenceDb = 1.5f, airDb = 1.0f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = (p.warmthDb + 12f) / 24f, visualParamB = (p.airDb + 12f) / 24f,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun VocalEnhancerPedal(p: VocalEnhancerParams, trackName: String, peak: Float, onUpdate: (VocalEnhancerParams) -> Unit) {
    GrandBoutiquePedalFaceplate(
        title = "Vocal Enhancer", subtitle = "AIR & BODY", badgeLine = "EXCITER • STEREO",
        trackName = trackName, palette = GrandPedalPalettes.EqEmerald, enabled = p.enabled,
        heroLabel = "CLARITY", heroValueText = pctText(p.clarity), heroNorm = p.clarity.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = { onUpdate(p.copy(clarity = it)) },
        secondaryKnobs = listOf(
            PedalMiniKnobSpec("BODY", pctText(p.body), p.body.coerceIn(0f, 1f)) { onUpdate(p.copy(body = it)) },
            PedalMiniKnobSpec("AIR", pctText(p.air), p.air.coerceIn(0f, 1f)) { onUpdate(p.copy(air = it)) }
        ),
        mix = p.mix, onMix = { onUpdate(p.copy(mix = it)) },
        presets = listOf(
            PedalPresetEntry("Crisp Vocal") { onUpdate(p.copy(body = 0.45f, clarity = 0.65f, air = 0.60f, mix = 0.75f)) },
            PedalPresetEntry("Silky Air") { onUpdate(p.copy(body = 0.30f, clarity = 0.50f, air = 0.85f, mix = 0.80f)) }
        ),
        peakLevel = peak, visualKind = PedalVisualKind.EQ_CURVE, visualParamA = p.body, visualParamB = p.air,
        layoutMode = PedalLayoutMode.VERTICAL_FADERS,
        onToggleEnabled = { onUpdate(p.copy(enabled = !p.enabled)) }
    )
}

@Composable
fun OneKnobPedal(
    title: String,
    subtitle: String,
    badgeLine: String,
    heroLabel: String,
    palette: PedalPalette,
    visualKind: PedalVisualKind,
    enabled: Boolean,
    amount: Float,
    trackName: String,
    peak: Float,
    grDb: Float = 0f,
    onToggleEnabled: () -> Unit,
    onAmount: (Float) -> Unit
) {
    GrandBoutiquePedalFaceplate(
        title = title, subtitle = subtitle, badgeLine = badgeLine, trackName = trackName,
        palette = palette, enabled = enabled,
        heroLabel = heroLabel, heroValueText = pctText(amount), heroNorm = amount.coerceIn(0f, 1f),
        heroScaleLabels = listOf(0f to "0%", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%", 1f to "100%"),
        onHeroNormChange = onAmount, secondaryKnobs = emptyList(), mix = amount, showMixSlider = false,
        presets = listOf(
            PedalPresetEntry("Subtle") { onAmount(0.28f) },
            PedalPresetEntry("Balanced") { onAmount(0.55f) },
            PedalPresetEntry("Strong") { onAmount(0.85f) }
        ),
        peakLevel = peak, grDb = grDb, visualKind = visualKind, visualParamA = amount, visualParamB = amount,
        onToggleEnabled = onToggleEnabled
    )
}
