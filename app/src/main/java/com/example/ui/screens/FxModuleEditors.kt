package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.audio.*
import kotlin.math.roundToInt

/**
 * Routes ALL 63 v3.5 studio effects to the unified clean boutique matte pedal aesthetic
 * (MXR Phase-90 style: minimal clutter, giant central hero knob, clean side knobs preserving
 * every real DSP parameter, horizontal IN/OUT meters, BYPASS, presets & MIX ruler slider).
 * The v3.5 audio engine and DSP classes remain completely untouched.
 */
@Composable
fun FxModuleEditorContent(
    fxType: FxType,
    chain: TrackFxChain,
    meters: MeterSnapshot,
    trackId: String,
    onUpdateFx: ((TrackFxChain) -> TrackFxChain) -> Unit,
    onOpenTunePro: (Boolean) -> Unit,
    track: StudioTrack? = null,
    selectedClipId: String? = null,
    playheadSec: Double = 0.0,
    onSeek: ((Double) -> Unit)? = null,
    onAutoDetectKey: () -> Unit = {}
) {
    val grDb = meters.trackGrDb[trackId] ?: 0f
    val mbGr = meters.trackMbGr[trackId] ?: Triple(0f, 0f, 0f)
    val trackPeak = meters.trackPeaks[trackId] ?: 0f
    val trackName = track?.name ?: "Vocal"

    when (fxType) {
        // ── FL Studio Iconic Specials ──
        FxType.FL_SOUNDGOODIZER -> SoundgoodizerPedal(chain.flSoundgoodizer, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flSoundgoodizer = next) }
        }
        FxType.FL_GROSS_BEAT -> GrossBeatPedal(chain.flGrossBeat, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flGrossBeat = next) }
        }
        FxType.FL_EFFECTOR -> EffectorPedal(chain.flEffector, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flEffector = next) }
        }
        FxType.FL_TRANSIENT -> TransientPedal(chain.flTransient, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flTransient = next) }
        }
        FxType.FL_BASS_BOOST -> BassBoostPedal(chain.flBassBoost, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flBassBoost = next) }
        }
        FxType.FL_SQUEEZE -> SqueezePedal(chain.flSqueeze, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flSqueeze = next) }
        }
        FxType.FL_FREQ_SPLITTER -> FreqSplitterPedal(chain.flFreqSplitter, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flFreqSplitter = next) }
        }
        FxType.FL_PANOMATIC -> PanOMaticPedal(chain.flPanOMatic, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flPanOMatic = next) }
        }

        // ── Pitch & Harmonizers ──
        FxType.GRAND_TUNE -> VintageSapphireTuneRack(
            params = chain.grandTune,
            trackName = trackName,
            peakLevel = trackPeak,
            detectedNote = meters.detectedPitchNote,
            detectedHz = meters.detectedPitchHz,
            onUpdate = { next -> onUpdateFx { it.copy(grandTune = next) } },
            onAutoDetectKey = onAutoDetectKey,
            onOpenPitchEditor = { onOpenTunePro(true) }
        )
        FxType.VOCAL_TUNE_LITE -> VocalTuneLitePedal(
            p = chain.vocalTuneLite,
            trackName = trackName,
            peak = trackPeak,
            onUpdate = { next -> onUpdateFx { it.copy(vocalTuneLite = next) } },
            onAutoDetectKey = onAutoDetectKey
        )
        FxType.GRAND_HARMONIZER -> GrandHarmonizerPedal(chain.grandHarmonizer, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(grandHarmonizer = next) }
        }
        FxType.VOCAL_HARMONIZER -> VocalHarmonizerPedal(chain.harmonizer, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(harmonizer = next) }
        }
        FxType.VOCAL_HARMONIZER_2 -> VocalHarmonizer2Pedal(chain.vocalHarmonizer2, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(vocalHarmonizer2 = next) }
        }

        // ── Reverb & Space ──
        FxType.GRAND_REVERB -> {
            val p = chain.grandReverb
            VintageBurgundyReverbRack(
                title = "Grand Reverb",
                enabled = p.enabled,
                trackName = trackName,
                preDelayMs = p.preDelayMs,
                roomSize = p.size,
                decay = p.decay,
                damping = p.damping,
                width = p.width,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(enabled = !it.grandReverb.enabled)) } },
                onPreDelay = { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(preDelayMs = v)) } },
                onSize = { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(size = v)) } },
                onDecay = { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(decay = v)) } },
                onDamping = { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(damping = v)) } },
                onWidth = { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(width = v)) } },
                onMix = { v -> onUpdateFx { it.copy(grandReverb = it.grandReverb.copy(mix = v)) } }
            )
        }
        FxType.GRAND_REEVERB -> {
            val p = chain.reeverb2
            GrandReverbBoutiquePedal(
                enabled = p.enabled,
                trackName = trackName,
                preDelayMs = p.preDelayMs,
                roomSize = p.size,
                decay = p.decay,
                damping = p.damping,
                width = 1.0f,
                mix = p.wet,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(reeverb2 = it.reeverb2.copy(enabled = !it.reeverb2.enabled)) } },
                onPreDelay = { v -> onUpdateFx { it.copy(reeverb2 = it.reeverb2.copy(preDelayMs = v)) } },
                onSize = { v -> onUpdateFx { it.copy(reeverb2 = it.reeverb2.copy(size = v)) } },
                onDecay = { v -> onUpdateFx { it.copy(reeverb2 = it.reeverb2.copy(decay = v)) } },
                onDamping = { v -> onUpdateFx { it.copy(reeverb2 = it.reeverb2.copy(damping = v)) } },
                onWidth = {},
                onMix = { v -> onUpdateFx { it.copy(reeverb2 = it.reeverb2.copy(wet = v)) } }
            )
        }
        FxType.REEVERB_2 -> Reeverb2Pedal(chain.reeverb2, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(reeverb2 = next) }
        }
        FxType.STEREO_REVERB -> {
            val p = chain.stereoReverb
            VintageBurgundyReverbRack(
                title = "Stereo Reverb",
                enabled = p.enabled,
                trackName = trackName,
                preDelayMs = p.preDelayMs,
                roomSize = p.roomSize,
                decay = (p.mass * 0.85f).coerceIn(0.05f, 0.98f),
                damping = p.damping,
                width = p.width,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(enabled = !it.stereoReverb.enabled)) } },
                onPreDelay = { v -> onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(preDelayMs = v)) } },
                onSize = { v -> onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(roomSize = v)) } },
                onDecay = { v -> onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(mass = v)) } },
                onDamping = { v -> onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(damping = v)) } },
                onWidth = { v -> onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(width = v)) } },
                onMix = { v -> onUpdateFx { it.copy(stereoReverb = it.stereoReverb.copy(mix = v)) } }
            )
        }
        FxType.DE_REVERB -> DeReverbPedal(chain.deReverb, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(deReverb = next) }
        }

        // ── Delay ──
        FxType.GRAND_DELAY -> {
            val p = chain.grandDelay
            VintageCopperDelayRack(
                title = "Grand Delay",
                enabled = p.enabled,
                trackName = trackName,
                timeLMs = p.timeLMs,
                timeRMs = p.timeRMs,
                feedback = p.feedback,
                tone = (p.highCutHz / 15000f).coerceIn(0f, 1f),
                pingPong = p.pingPong,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(enabled = !it.grandDelay.enabled)) } },
                onTimeL = { v -> onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(timeLMs = v)) } },
                onTimeR = { v -> onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(timeRMs = v)) } },
                onFeedback = { v -> onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(feedback = v)) } },
                onTone = { v -> onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(highCutHz = 1200f + v * 13800f)) } },
                onTogglePingPong = { onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(pingPong = !it.grandDelay.pingPong)) } },
                onMix = { v -> onUpdateFx { it.copy(grandDelay = it.grandDelay.copy(mix = v)) } }
            )
        }
        FxType.H_DELAY -> HDelayPedal(chain.hDelay, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(hDelay = next) }
        }
        FxType.PING_PONG_DELAY -> {
            val p = chain.pingPongDelay
            VintageCopperDelayRack(
                title = "Ping-Pong Delay",
                enabled = p.enabled,
                trackName = trackName,
                timeLMs = p.timeMs,
                timeRMs = (p.timeMs * 1.33f).coerceAtMost(1200f),
                feedback = p.feedback,
                tone = p.tone,
                pingPong = true,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(pingPongDelay = it.pingPongDelay.copy(enabled = !it.pingPongDelay.enabled)) } },
                onTimeL = { v -> onUpdateFx { it.copy(pingPongDelay = it.pingPongDelay.copy(timeMs = v)) } },
                onTimeR = { v -> onUpdateFx { it.copy(pingPongDelay = it.pingPongDelay.copy(timeMs = (v / 1.33f).coerceIn(40f, 1200f))) } },
                onFeedback = { v -> onUpdateFx { it.copy(pingPongDelay = it.pingPongDelay.copy(feedback = v)) } },
                onTone = { v -> onUpdateFx { it.copy(pingPongDelay = it.pingPongDelay.copy(tone = v)) } },
                onTogglePingPong = {},
                onMix = { v -> onUpdateFx { it.copy(pingPongDelay = it.pingPongDelay.copy(mix = v)) } }
            )
        }
        FxType.STEALTH_DELAY -> StealthDelayPedal(chain.stealthDelay, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(stealthDelay = next) }
        }

        // ── EQ & Tone ──
        FxType.PEQ_2 -> VintageOlivePeq2Rack(chain.peq2, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(peq2 = next) }
        }
        FxType.GRAND_EQ -> VintageOliveGrandEqRack(chain.grandEq, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(grandEq = next) }
        }
        FxType.EQ_3BAND -> Eq3BandPedal(chain.eq3Band, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(eq3Band = next) }
        }
        FxType.EQ_4BAND -> Eq4BandPedal(chain.eq4Band, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(eq4Band = next) }
        }
        FxType.DYNAMIC_EQ -> DynamicEqPedal(chain.dynamicEq, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(dynamicEq = next) }
        }
        FxType.TUNE_EQ -> TuneEqPedal(chain.tuneEq, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(tuneEq = next) }
        }
        FxType.VOCAL_ENHANCER -> VocalEnhancerPedal(chain.vocalEnhancer, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(vocalEnhancer = next) }
        }
        FxType.ONE_KNOB_BRIGHTER -> OneKnobPedal(
            title = "One-Knob Brighter", subtitle = "VOCAL AIR", badgeLine = "HIGH SHELF • SHINE",
            heroLabel = "BRIGHTER", palette = GrandExtraPalettes.Gold, visualKind = PedalVisualKind.EQ_CURVE,
            enabled = chain.okBrighter.enabled, amount = chain.okBrighter.amount, trackName = trackName, peak = trackPeak,
            onToggleEnabled = { onUpdateFx { it.copy(okBrighter = it.okBrighter.copy(enabled = !it.okBrighter.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okBrighter = it.okBrighter.copy(amount = v)) } }
        )

        // ── Dynamics ──
        FxType.GRAND_COMPRESSOR -> {
            val p = chain.grandCompressor
            VintageCrimsonCompRack(
                title = "Grand Compressor",
                enabled = p.enabled,
                trackName = trackName,
                thresholdDb = p.thresholdDb,
                ratio = p.ratio,
                attackMs = p.attackMs,
                releaseMs = p.releaseMs,
                makeupDb = p.makeupDb,
                mix = p.mix,
                grDb = grDb,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(enabled = !it.grandCompressor.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(thresholdDb = v)) } },
                onRatio = { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(ratio = v)) } },
                onAttack = { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(attackMs = v)) } },
                onRelease = { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(releaseMs = v)) } },
                onMakeup = { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(makeupDb = v)) } },
                onMix = { v -> onUpdateFx { it.copy(grandCompressor = it.grandCompressor.copy(mix = v)) } }
            )
        }
        FxType.COMPRESSOR -> {
            val p = chain.compressor
            VintageCrimsonCompRack(
                title = "Compressor",
                enabled = p.enabled,
                trackName = trackName,
                thresholdDb = p.thresholdDb,
                ratio = p.ratio,
                attackMs = p.attackMs,
                releaseMs = p.releaseMs,
                makeupDb = p.makeupDb,
                mix = p.amount,
                grDb = grDb,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(compressor = it.compressor.copy(enabled = !it.compressor.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(compressor = it.compressor.copy(thresholdDb = v)) } },
                onRatio = { v -> onUpdateFx { it.copy(compressor = it.compressor.copy(ratio = v)) } },
                onAttack = { v -> onUpdateFx { it.copy(compressor = it.compressor.copy(attackMs = v)) } },
                onRelease = { v -> onUpdateFx { it.copy(compressor = it.compressor.copy(releaseMs = v)) } },
                onMakeup = { v -> onUpdateFx { it.copy(compressor = it.compressor.copy(makeupDb = v)) } },
                onMix = { v -> onUpdateFx { it.copy(compressor = it.compressor.copy(amount = v)) } }
            )
        }
        FxType.VOCAL_LEVELER -> VocalLevelerPedal(chain.vocalLeveler, trackName, grDb, trackPeak) { next ->
            onUpdateFx { it.copy(vocalLeveler = next) }
        }
        FxType.MULTIBAND_COMP -> MultibandCompPedal(chain.multibandComp, trackName, mbGr, trackPeak) { next ->
            onUpdateFx { it.copy(multibandComp = next) }
        }
        FxType.GRAND_LIMITER -> {
            val p = chain.grandLimiter
            VintageGunmetalLimiterRack(
                title = "Grand Limiter",
                enabled = p.enabled,
                trackName = trackName,
                thresholdDb = p.thresholdDb,
                ceilingDb = p.ceilingDb,
                releaseMs = p.releaseMs,
                punch = p.punch,
                grDb = grDb,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(enabled = !it.grandLimiter.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(thresholdDb = v)) } },
                onCeiling = { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(ceilingDb = v)) } },
                onRelease = { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(releaseMs = v)) } },
                onPunch = { v -> onUpdateFx { it.copy(grandLimiter = it.grandLimiter.copy(punch = v)) } }
            )
        }
        FxType.LIMITER -> {
            val p = chain.limiter
            VintageGunmetalLimiterRack(
                title = "Limiter",
                enabled = p.enabled,
                trackName = trackName,
                thresholdDb = p.thresholdDb,
                ceilingDb = p.ceilingDb,
                releaseMs = p.releaseMs,
                grDb = grDb,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(limiter = it.limiter.copy(enabled = !it.limiter.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(limiter = it.limiter.copy(thresholdDb = v)) } },
                onCeiling = { v -> onUpdateFx { it.copy(limiter = it.limiter.copy(ceilingDb = v)) } },
                onRelease = { v -> onUpdateFx { it.copy(limiter = it.limiter.copy(releaseMs = v)) } }
            )
        }
        FxType.ONE_KNOB_PUNCHY -> OneKnobPedal(
            title = "One-Knob Punchy", subtitle = "TRANSIENT PUNCH", badgeLine = "SNAP • ATTACK",
            heroLabel = "PUNCH", palette = GrandPedalPalettes.CompCrimson, visualKind = PedalVisualKind.COMP_CURVE,
            enabled = chain.oneKnobPunchy.enabled, amount = chain.oneKnobPunchy.punch, trackName = trackName, peak = trackPeak, grDb = grDb,
            onToggleEnabled = { onUpdateFx { it.copy(oneKnobPunchy = it.oneKnobPunchy.copy(enabled = !it.oneKnobPunchy.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(oneKnobPunchy = it.oneKnobPunchy.copy(punch = v)) } }
        )
        FxType.ONE_KNOB_LOUDER -> OneKnobPedal(
            title = "Grand Louder", subtitle = "LOUDNESS MAX", badgeLine = "LIMITER • LUFS",
            heroLabel = "LOUDER", palette = GrandExtraPalettes.Gold, visualKind = PedalVisualKind.LIMITER_WALL,
            enabled = chain.okLouder.enabled, amount = chain.okLouder.amount, trackName = trackName, peak = trackPeak, grDb = grDb,
            onToggleEnabled = { onUpdateFx { it.copy(okLouder = it.okLouder.copy(enabled = !it.okLouder.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okLouder = it.okLouder.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_PUMPER -> OneKnobPedal(
            title = "Gross Beat Pump", subtitle = "SIDECHAIN PUMP", badgeLine = "RHYTHMIC • 4/4",
            heroLabel = "PUMP", palette = GrandExtraPalettes.Copper, visualKind = PedalVisualKind.DELAY_TAPS,
            enabled = chain.okPumper.enabled, amount = chain.okPumper.amount, trackName = trackName, peak = trackPeak,
            onToggleEnabled = { onUpdateFx { it.copy(okPumper = it.okPumper.copy(enabled = !it.okPumper.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okPumper = it.okPumper.copy(amount = v)) } }
        )

        // ── Distortion, Saturation & Amp ──
        FxType.GRAND_SATURATOR -> VintageCrimsonSaturatorRack(chain.grandSaturator, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(grandSaturator = next) }
        }
        FxType.SATURATOR -> TapeSaturatorPedal(chain.saturator, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(saturator = next) }
        }
        FxType.ONE_KNOB_DRIVER -> OneKnobPedal(
            title = "Grand Driver", subtitle = "TURBO DRIVE", badgeLine = "HARMONIC GRIT",
            heroLabel = "DRIVE", palette = GrandExtraPalettes.Copper, visualKind = PedalVisualKind.COMP_CURVE,
            enabled = chain.okDriver.enabled, amount = chain.okDriver.amount, trackName = trackName, peak = trackPeak,
            onToggleEnabled = { onUpdateFx { it.copy(okDriver = it.okDriver.copy(enabled = !it.okDriver.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okDriver = it.okDriver.copy(amount = v)) } }
        )
        FxType.GUITAR_AMP -> GuitarAmpPedal(chain.guitarAmp, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(guitarAmp = next) }
        }
        FxType.VINTAGE_LOFI -> VintageLoFiPedal(chain.vintage, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(vintage = next) }
        }

        // ── Modulation ──
        FxType.GRAND_CHORUS -> {
            val p = chain.grandChorus
            VintageCobaltChorusRack(
                title = "Grand Chorus",
                enabled = p.enabled,
                trackName = trackName,
                rateHz = p.rateHz,
                depth = p.depth,
                spread = p.spread,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(enabled = !it.grandChorus.enabled)) } },
                onRate = { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(rateHz = v)) } },
                onDepth = { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(depth = v)) } },
                onSpread = { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(spread = v)) } },
                onMix = { v -> onUpdateFx { it.copy(grandChorus = it.grandChorus.copy(mix = v)) } }
            )
        }
        FxType.CHORUS -> {
            val p = chain.chorus
            VintageCobaltChorusRack(
                title = "Chorus",
                enabled = p.enabled,
                trackName = trackName,
                rateHz = p.rateHz,
                depth = p.depth,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(chorus = it.chorus.copy(enabled = !it.chorus.enabled)) } },
                onRate = { v -> onUpdateFx { it.copy(chorus = it.chorus.copy(rateHz = v)) } },
                onDepth = { v -> onUpdateFx { it.copy(chorus = it.chorus.copy(depth = v)) } },
                onMix = { v -> onUpdateFx { it.copy(chorus = it.chorus.copy(mix = v)) } }
            )
        }
        FxType.CHORUS_ENSEMBLE -> {
            val p = chain.chorusEnsemble
            GrandChorusBoutiquePedal(
                title = "Grand Ensemble",
                badgeLine = "MULTI-VOICE • WIDE",
                enabled = p.enabled,
                trackName = trackName,
                rateHz = p.rateHz,
                depth = p.depth,
                mix = p.mix,
                extraKnobs = listOf(
                    PedalMiniKnobSpec("VOICES", "${(p.voices * 100).roundToInt()}%", p.voices.coerceIn(0f, 1f)) { v ->
                        onUpdateFx { it.copy(chorusEnsemble = it.chorusEnsemble.copy(voices = v)) }
                    },
                    PedalMiniKnobSpec("WIDTH", "${(p.width * 100).roundToInt()}%", p.width.coerceIn(0f, 1f)) { v ->
                        onUpdateFx { it.copy(chorusEnsemble = it.chorusEnsemble.copy(width = v)) }
                    }
                ),
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(chorusEnsemble = it.chorusEnsemble.copy(enabled = !it.chorusEnsemble.enabled)) } },
                onRate = { v -> onUpdateFx { it.copy(chorusEnsemble = it.chorusEnsemble.copy(rateHz = v)) } },
                onDepth = { v -> onUpdateFx { it.copy(chorusEnsemble = it.chorusEnsemble.copy(depth = v)) } },
                onMix = { v -> onUpdateFx { it.copy(chorusEnsemble = it.chorusEnsemble.copy(mix = v)) } }
            )
        }
        FxType.FLANGER -> VintageAmberFlangerRack(chain.flanger, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(flanger = next) }
        }
        FxType.PHASER -> {
            val p = chain.phaser
            GrandPhaserOrangeFaceplate(
                enabled = p.enabled,
                trackName = trackName,
                rateHz = p.rateHz,
                depth = p.depth,
                feedback = p.feedback,
                mix = p.mix,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(phaser = it.phaser.copy(enabled = !it.phaser.enabled)) } },
                onRate = { v -> onUpdateFx { it.copy(phaser = it.phaser.copy(rateHz = v)) } },
                onDepth = { v -> onUpdateFx { it.copy(phaser = it.phaser.copy(depth = v)) } },
                onFeedback = { v -> onUpdateFx { it.copy(phaser = it.phaser.copy(feedback = v)) } },
                onMix = { v -> onUpdateFx { it.copy(phaser = it.phaser.copy(mix = v)) } }
            )
        }
        FxType.TREMOLO -> TremoloPedal(chain.tremolo, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(tremolo = next) }
        }

        // ── Stereo & Utility ──
        FxType.STEREO_WIDTH -> StereoWidthPedal(chain.stereoWidth, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(stereoWidth = next) }
        }
        FxType.ONE_KNOB_WIDER -> OneKnobPedal(
            title = "Grand Shimmer", subtitle = "STEREO WIDEN", badgeLine = "OCTAVE • GLOW",
            heroLabel = "WIDTH", palette = GrandExtraPalettes.Ocean, visualKind = PedalVisualKind.REVERB_RIPPLES,
            enabled = chain.okWider.enabled, amount = chain.okWider.amount, trackName = trackName, peak = trackPeak,
            onToggleEnabled = { onUpdateFx { it.copy(okWider = it.okWider.copy(enabled = !it.okWider.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okWider = it.okWider.copy(amount = v)) } }
        )
        FxType.ONE_KNOB_SMOOTHER -> OneKnobPedal(
            title = "Grand Gain", subtitle = "CLEAN TRIM", badgeLine = "TRANSPARENT BOOST",
            heroLabel = "GAIN", palette = GrandExtraPalettes.Sepia, visualKind = PedalVisualKind.COMP_CURVE,
            enabled = chain.okSmoother.enabled, amount = chain.okSmoother.amount, trackName = trackName, peak = trackPeak,
            onToggleEnabled = { onUpdateFx { it.copy(okSmoother = it.okSmoother.copy(enabled = !it.okSmoother.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okSmoother = it.okSmoother.copy(amount = v)) } }
        )

        // ── Filters & Creative ──
        FxType.LOVE_PHILTER -> LovePhilterPedal(chain.lovePhilter, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(lovePhilter = next) }
        }
        FxType.ONE_KNOB_FILTER -> OneKnobPedal(
            title = "Grand Filter", subtitle = "RESONANT SWEEP", badgeLine = "LOW-PASS • WARM",
            heroLabel = "CUTOFF", palette = GrandExtraPalettes.Gold, visualKind = PedalVisualKind.EQ_CURVE,
            enabled = chain.okFilter.enabled, amount = chain.okFilter.amount, trackName = trackName, peak = trackPeak,
            onToggleEnabled = { onUpdateFx { it.copy(okFilter = it.okFilter.copy(enabled = !it.okFilter.enabled)) } },
            onAmount = { v -> onUpdateFx { it.copy(okFilter = it.okFilter.copy(amount = v)) } }
        )
        FxType.TELEPHONE -> TelephonePedal(chain.telephone, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(telephone = next) }
        }
        FxType.UNDERWATER -> UnderwaterPedal(chain.underwater, trackName, trackPeak) { next ->
            onUpdateFx { it.copy(underwater = next) }
        }

        // ── Gate, De-Esser & Denoiser ──
        FxType.GRAND_DE_ESSER -> {
            val p = chain.grandDeEsser
            VintageBronzeDeEsserRack(
                title = "Grand De-Esser",
                enabled = p.enabled,
                trackName = trackName,
                thresholdDb = p.thresholdDb,
                freqHz = p.freqHz,
                amount = p.amount,
                smooth = p.smooth,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandDeEsser = it.grandDeEsser.copy(enabled = !it.grandDeEsser.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(grandDeEsser = it.grandDeEsser.copy(thresholdDb = v)) } },
                onFreq = { v -> onUpdateFx { it.copy(grandDeEsser = it.grandDeEsser.copy(freqHz = v)) } },
                onAmount = { v -> onUpdateFx { it.copy(grandDeEsser = it.grandDeEsser.copy(amount = v)) } },
                onSmooth = { v -> onUpdateFx { it.copy(grandDeEsser = it.grandDeEsser.copy(smooth = v)) } }
            )
        }
        FxType.DE_ESSER -> {
            val p = chain.deEsser
            VintageBronzeDeEsserRack(
                title = "De-Esser",
                enabled = p.enabled,
                trackName = trackName,
                thresholdDb = p.thresholdDb,
                freqHz = p.freqHz,
                amount = p.reduction,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(deEsser = it.deEsser.copy(enabled = !it.deEsser.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(deEsser = it.deEsser.copy(thresholdDb = v)) } },
                onFreq = { v -> onUpdateFx { it.copy(deEsser = it.deEsser.copy(freqHz = v)) } },
                onAmount = { v -> onUpdateFx { it.copy(deEsser = it.deEsser.copy(reduction = v)) } }
            )
        }
        FxType.GRAND_GATE -> {
            val g = chain.grandGate
            VintageSteelNoiseGateRack(
                title = "Grand Gate",
                enabled = g.enabled,
                trackName = trackName,
                thresholdDb = g.thresholdDb,
                releaseMs = g.releaseMs,
                thirdLabel = "HOLD",
                thirdText = "${g.holdMs.roundToInt()}ms",
                thirdNorm = (g.holdMs / 250f).coerceIn(0f, 1f),
                onThirdChange = { n -> onUpdateFx { it.copy(grandGate = it.grandGate.copy(holdMs = n * 250f)) } },
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandGate = it.grandGate.copy(enabled = !it.grandGate.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(grandGate = it.grandGate.copy(thresholdDb = v)) } },
                onRelease = { v -> onUpdateFx { it.copy(grandGate = it.grandGate.copy(releaseMs = v)) } }
            )
        }
        FxType.GATE_EXPANDER -> {
            val g = chain.gateExpander
            VintageSteelNoiseGateRack(
                title = "Noise Gate",
                enabled = g.enabled,
                trackName = trackName,
                thresholdDb = g.thresholdDb,
                releaseMs = g.releaseMs,
                thirdLabel = "RATIO",
                thirdText = String.format("%.1f:1", g.ratio),
                thirdNorm = ((g.ratio - 1f) / 9f).coerceIn(0f, 1f),
                onThirdChange = { n -> onUpdateFx { it.copy(gateExpander = it.gateExpander.copy(ratio = 1f + n * 9f)) } },
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(gateExpander = it.gateExpander.copy(enabled = !it.gateExpander.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(gateExpander = it.gateExpander.copy(thresholdDb = v)) } },
                onRelease = { v -> onUpdateFx { it.copy(gateExpander = it.gateExpander.copy(releaseMs = v)) } }
            )
        }
        FxType.GRAND_DENOISER -> {
            val d = chain.grandDenoiser
            VintageEmeraldDenoiserRack(
                title = "Grand Denoiser",
                enabled = d.enabled,
                trackName = trackName,
                thresholdDb = d.thresholdDb,
                reduction = d.reduction,
                thirdLabel = "GUARD",
                thirdVal = d.hissGuard,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(grandDenoiser = it.grandDenoiser.copy(enabled = !it.grandDenoiser.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(grandDenoiser = it.grandDenoiser.copy(thresholdDb = v)) } },
                onReduction = { v -> onUpdateFx { it.copy(grandDenoiser = it.grandDenoiser.copy(reduction = v)) } },
                onThirdChange = { v -> onUpdateFx { it.copy(grandDenoiser = it.grandDenoiser.copy(hissGuard = v)) } }
            )
        }
        FxType.DENOISER -> {
            val d = chain.denoiser
            VintageEmeraldDenoiserRack(
                title = "Denoiser",
                enabled = d.enabled,
                trackName = trackName,
                thresholdDb = d.thresholdDb,
                reduction = d.reduction,
                thirdLabel = "SMOOTH",
                thirdVal = d.smooth,
                peakLevel = trackPeak,
                onToggleEnabled = { onUpdateFx { it.copy(denoiser = it.denoiser.copy(enabled = !it.denoiser.enabled)) } },
                onThreshold = { v -> onUpdateFx { it.copy(denoiser = it.denoiser.copy(thresholdDb = v)) } },
                onReduction = { v -> onUpdateFx { it.copy(denoiser = it.denoiser.copy(reduction = v)) } },
                onThirdChange = { v -> onUpdateFx { it.copy(denoiser = it.denoiser.copy(smooth = v)) } }
            )
        }
    }
}
