package com.example.audio

import org.json.JSONArray
import org.json.JSONObject

/**
 * Explicit, ProGuard-safe JSON serializer/deserializer for EVERY TrackFxChain effect,
 * Send A/B buses, Master bus, and Studio Audio Settings.
 * Guarantees opening Recent/Saved projects restores EVERY enabled effect & knob accurately.
 */
object FxStateCodec {

    fun encodeTrackFx(fx: TrackFxChain): JSONObject = JSONObject().apply {
        put("grandTune", JSONObject().apply {
            val p = fx.grandTune
            put("en", p.enabled); put("auto", p.autoDetect); put("root", p.rootNote)
            put("scale", p.scale.name); put("retune", p.retuneTimeMs.toDouble())
            put("amt", p.retuneAmount.toDouble()); put("vol", p.volumeDb.toDouble())
            put("form", p.formantCorr.toDouble()); put("hum", p.humanize.toDouble())
            put("vDep", p.vibratoDepth.toDouble()); put("vRate", p.vibratoRate.toDouble())
            put("vPre", p.vibratoPreDelayMs.toDouble()); put("vRD", p.vibratoRateDelayMs.toDouble())
            put("mix", p.mix.toDouble())
            put("notes", JSONArray().apply { p.enabledNotes.forEach { put(it) } })
        })
        put("vocalTuneLite", JSONObject().apply {
            put("en", fx.vocalTuneLite.enabled); put("root", fx.vocalTuneLite.rootNote)
            put("scale", fx.vocalTuneLite.scale.name); put("amt", fx.vocalTuneLite.amount.toDouble())
        })
        put("harmonizer", encFlags(fx.harmonizer.enabled,
            "i1" to fx.harmonizer.interval1, "i2" to fx.harmonizer.interval2,
            "sp" to fx.harmonizer.spread, "mix" to fx.harmonizer.mix))
        put("vocalHarmonizer2", JSONObject().apply {
            put("en", fx.vocalHarmonizer2.enabled); put("auto", fx.vocalHarmonizer2.autoKey)
            put("dry", fx.vocalHarmonizer2.dryDb.toDouble()); put("wet", fx.vocalHarmonizer2.wetDb.toDouble())
            put("spread", fx.vocalHarmonizer2.spread.toDouble())
            put("voices", JSONArray().apply {
                fx.vocalHarmonizer2.voices.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id); put("semi", v.intervalSemitones); put("fine", v.fineTuneCents.toDouble())
                        put("gain", v.gainDb.toDouble()); put("dly", v.delayMs.toDouble())
                        put("form", v.formantPct.toDouble()); put("pan", v.pan.toDouble())
                        put("m", v.muted); put("s", v.solo)
                    })
                }
            })
        })
        put("grandHarmonizer", JSONObject().apply {
            val p = fx.grandHarmonizer
            put("en", p.enabled); put("v1", p.voice1Semi); put("v2", p.voice2Semi); put("v3", p.voice3Semi); put("v4", p.voice4Semi)
            put("form", p.formantShift.toDouble()); put("spread", p.spread.toDouble()); put("mix", p.mix.toDouble())
        })
        put("tuneEq", encFlags(fx.tuneEq.enabled, "lc" to fx.tuneEq.lowCutHz, "w" to fx.tuneEq.warmthDb, "pr" to fx.tuneEq.presenceDb, "air" to fx.tuneEq.airDb))
        put("vocalEnhancer", encFlags(fx.vocalEnhancer.enabled, "body" to fx.vocalEnhancer.body, "cl" to fx.vocalEnhancer.clarity, "air" to fx.vocalEnhancer.air, "mix" to fx.vocalEnhancer.mix))
        put("deEsser", encFlags(fx.deEsser.enabled, "f" to fx.deEsser.freqHz, "t" to fx.deEsser.thresholdDb, "r" to fx.deEsser.reduction))
        put("grandDeEsser", encFlags(fx.grandDeEsser.enabled, "f" to fx.grandDeEsser.freqHz, "t" to fx.grandDeEsser.thresholdDb, "a" to fx.grandDeEsser.amount, "sm" to fx.grandDeEsser.smooth))
        put("vocalLeveler", encFlags(fx.vocalLeveler.enabled, "tgt" to fx.vocalLeveler.targetDb, "spd" to fx.vocalLeveler.speed, "rng" to fx.vocalLeveler.rangeDb))
        put("peq2", JSONObject().apply {
            put("en", fx.peq2.enabled)
            put("bands", JSONArray().apply {
                fx.peq2.bands.forEach { b ->
                    put(JSONObject().apply {
                        put("f", b.freqHz.toDouble()); put("g", b.gainDb.toDouble())
                        put("q", b.q.toDouble()); put("type", b.type.name)
                    })
                }
            })
        })
        put("grandEq", encFlags(fx.grandEq.enabled,
            "l" to fx.grandEq.lowDb, "lm" to fx.grandEq.lowMidDb, "m" to fx.grandEq.midDb,
            "hm" to fx.grandEq.highMidDb, "air" to fx.grandEq.airDb, "tilt" to fx.grandEq.tiltDb,
            "w" to fx.grandEq.warmth, "sw" to fx.grandEq.sideWidth))
        put("eq3Band", encFlags(fx.eq3Band.enabled, "l" to fx.eq3Band.lowGainDb, "m" to fx.eq3Band.midGainDb, "mf" to fx.eq3Band.midFreqHz, "h" to fx.eq3Band.highGainDb))
        put("eq4Band", encFlags(fx.eq4Band.enabled,
            "l" to fx.eq4Band.lowGainDb, "lm" to fx.eq4Band.lowMidGainDb, "hm" to fx.eq4Band.highMidGainDb, "h" to fx.eq4Band.highGainDb,
            "lf" to fx.eq4Band.lowFreqHz, "mf" to fx.eq4Band.midFreqHz, "hf" to fx.eq4Band.highFreqHz))
        put("dynamicEq", encFlags(fx.dynamicEq.enabled,
            "l" to fx.dynamicEq.lowGainDb, "mf" to fx.dynamicEq.midFreqHz, "mt" to fx.dynamicEq.midThreshDb,
            "mr" to fx.dynamicEq.midRangeDb, "h" to fx.dynamicEq.highGainDb))
        put("compressor", JSONObject().apply {
            val p = fx.compressor
            put("en", p.enabled); put("t", p.thresholdDb.toDouble()); put("r", p.ratio.toDouble())
            put("a", p.attackMs.toDouble()); put("rel", p.releaseMs.toDouble()); put("k", p.kneeDb.toDouble())
            put("rng", p.rangeDb.toDouble()); put("hld", p.holdMs.toDouble()); put("m", p.makeupDb.toDouble())
            put("amt", p.amount.toDouble()); put("la", p.lookahead); put("ad", p.adaptive)
        })
        put("grandCompressor", encFlags(fx.grandCompressor.enabled,
            "t" to fx.grandCompressor.thresholdDb, "r" to fx.grandCompressor.ratio, "a" to fx.grandCompressor.attackMs,
            "rel" to fx.grandCompressor.releaseMs, "k" to fx.grandCompressor.kneeDb, "m" to fx.grandCompressor.makeupDb,
            "sc" to fx.grandCompressor.scHpfAmt, "w" to fx.grandCompressor.warmth, "mix" to fx.grandCompressor.mix))
        put("multibandComp", encFlags(fx.multibandComp.enabled,
            "lt" to fx.multibandComp.lowThreshDb, "mt" to fx.multibandComp.midThreshDb, "ht" to fx.multibandComp.highThreshDb,
            "lr" to fx.multibandComp.lowRatio, "mr" to fx.multibandComp.midRatio, "hr" to fx.multibandComp.highRatio,
            "lg" to fx.multibandComp.lowGainDb, "mg" to fx.multibandComp.midGainDb, "hg" to fx.multibandComp.highGainDb,
            "st" to fx.multibandComp.subThreshDb, "pt" to fx.multibandComp.presThreshDb,
            "lx" to fx.multibandComp.lowXoverHz, "hx" to fx.multibandComp.highXoverHz))
        put("oneKnobPunchy", encFlags(fx.oneKnobPunchy.enabled, "p" to fx.oneKnobPunchy.punch))
        put("gateExpander", encFlags(fx.gateExpander.enabled, "t" to fx.gateExpander.thresholdDb, "r" to fx.gateExpander.ratio, "a" to fx.gateExpander.attackMs, "rel" to fx.gateExpander.releaseMs))
        put("grandGate", encFlags(fx.grandGate.enabled,
            "t" to fx.grandGate.thresholdDb, "h" to fx.grandGate.hysteresisDb, "rng" to fx.grandGate.rangeDb,
            "a" to fx.grandGate.attackMs, "hld" to fx.grandGate.holdMs, "rel" to fx.grandGate.releaseMs))
        put("limiter", encFlags(fx.limiter.enabled, "t" to fx.limiter.thresholdDb, "c" to fx.limiter.ceilingDb, "rel" to fx.limiter.releaseMs))
        put("grandLimiter", encFlags(fx.grandLimiter.enabled, "t" to fx.grandLimiter.thresholdDb, "c" to fx.grandLimiter.ceilingDb, "rel" to fx.grandLimiter.releaseMs, "p" to fx.grandLimiter.punch))
        put("denoiser", encFlags(fx.denoiser.enabled, "t" to fx.denoiser.thresholdDb, "r" to fx.denoiser.reduction, "s" to fx.denoiser.smooth))
        put("grandDenoiser", encFlags(fx.grandDenoiser.enabled, "t" to fx.grandDenoiser.thresholdDb, "r" to fx.grandDenoiser.reduction, "hg" to fx.grandDenoiser.hissGuard))
        put("deReverb", encFlags(fx.deReverb.enabled, "a" to fx.deReverb.amount, "s" to fx.deReverb.sensitivity, "tc" to fx.deReverb.tailClamp))
        put("stereoReverb", encodeReverb(fx.stereoReverb))
        put("grandReverb", JSONObject().apply {
            val p = fx.grandReverb
            put("en", p.enabled); put("size", p.size.toDouble()); put("dec", p.decay.toDouble())
            put("pre", p.preDelayMs.toDouble()); put("damp", p.damping.toDouble()); put("shim", p.shimmer.toDouble())
            put("mod", p.modulation.toDouble()); put("duck", p.ducking.toDouble()); put("w", p.width.toDouble())
            put("lc", p.lowCutHz.toDouble()); put("hc", p.highCutHz.toDouble()); put("frz", p.freeze); put("mix", p.mix.toDouble())
        })
        put("pingPongDelay", encodeDelay(fx.pingPongDelay))
        put("grandDelay", JSONObject().apply {
            val p = fx.grandDelay
            put("en", p.enabled); put("tl", p.timeLMs.toDouble()); put("tr", p.timeRMs.toDouble())
            put("fb", p.feedback.toDouble()); put("pp", p.pingPong); put("md", p.modDepth.toDouble())
            put("mr", p.modRateHz.toDouble()); put("drv", p.drive.toDouble()); put("df", p.diffusion.toDouble())
            put("duck", p.ducking.toDouble()); put("lc", p.lowCutHz.toDouble()); put("hc", p.highCutHz.toDouble()); put("mix", p.mix.toDouble())
        })
        put("chorus", encFlags(fx.chorus.enabled, "r" to fx.chorus.rateHz, "d" to fx.chorus.depth, "m" to fx.chorus.mix))
        put("grandChorus", encFlags(fx.grandChorus.enabled, "r" to fx.grandChorus.rateHz, "d" to fx.grandChorus.depth, "sp" to fx.grandChorus.spread, "m" to fx.grandChorus.mix))
        put("chorusEnsemble", encFlags(fx.chorusEnsemble.enabled,
            "r" to fx.chorusEnsemble.rateHz, "d" to fx.chorusEnsemble.depth,
            "v" to fx.chorusEnsemble.voices, "w" to fx.chorusEnsemble.width, "m" to fx.chorusEnsemble.mix))
        put("flanger", encFlags(fx.flanger.enabled, "r" to fx.flanger.rateHz, "d" to fx.flanger.depth, "fb" to fx.flanger.feedback, "m" to fx.flanger.mix))
        put("phaser", encFlags(fx.phaser.enabled, "r" to fx.phaser.rateHz, "d" to fx.phaser.depth, "fb" to fx.phaser.feedback, "m" to fx.phaser.mix))
        put("tremolo", encFlags(fx.tremolo.enabled, "r" to fx.tremolo.rateHz, "d" to fx.tremolo.depth, "sp" to fx.tremolo.stereoPhase))
        put("guitarAmp", encFlags(fx.guitarAmp.enabled,
            "g" to fx.guitarAmp.gain, "b" to fx.guitarAmp.bass, "m" to fx.guitarAmp.mid,
            "tr" to fx.guitarAmp.treble, "cab" to fx.guitarAmp.cabinet, "mix" to fx.guitarAmp.mix))
        put("saturator", encFlags(fx.saturator.enabled, "dr" to fx.saturator.drive, "t" to fx.saturator.tone, "m" to fx.saturator.mix))
        put("grandSaturator", encFlags(fx.grandSaturator.enabled, "dr" to fx.grandSaturator.drive, "b" to fx.grandSaturator.bias, "tg" to fx.grandSaturator.tapeGlue, "t" to fx.grandSaturator.tone, "m" to fx.grandSaturator.mix))
        put("telephone", encFlags(fx.telephone.enabled, "lc" to fx.telephone.lowCutHz, "hc" to fx.telephone.highCutHz, "g" to fx.telephone.grit, "m" to fx.telephone.mix))
        put("underwater", encFlags(fx.underwater.enabled, "c" to fx.underwater.cutoffHz, "res" to fx.underwater.resonance, "wb" to fx.underwater.wobble, "m" to fx.underwater.mix))
        put("vintage", encFlags(fx.vintage.enabled, "w" to fx.vintage.warmth, "wf" to fx.vintage.wowFlutter, "dr" to fx.vintage.drive, "hi" to fx.vintage.hiss, "m" to fx.vintage.mix))
        put("hDelay", JSONObject().apply {
            val p = fx.hDelay
            put("en", p.enabled); put("t", p.timeMs.toDouble()); put("fb", p.feedback.toDouble())
            put("an", p.analog.toDouble()); put("lc", p.lowCutHz.toDouble()); put("hc", p.highCutHz.toDouble())
            put("mr", p.modRate.toDouble()); put("md", p.modDepth.toDouble()); put("pp", p.pingPong); put("m", p.mix.toDouble())
        })
        put("lovePhilter", JSONObject().apply {
            val p = fx.lovePhilter
            put("en", p.enabled); put("mode", p.mode); put("c", p.cutoff.toDouble()); put("res", p.resonance.toDouble())
            put("env", p.envAmt.toDouble()); put("lfo", p.lfoRateHz.toDouble()); put("dr", p.drive.toDouble()); put("m", p.mix.toDouble())
        })
        put("reeverb2", encFlags(fx.reeverb2.enabled,
            "pre" to fx.reeverb2.preDelayMs, "hc" to fx.reeverb2.highCutHz, "lc" to fx.reeverb2.lowCutHz,
            "sz" to fx.reeverb2.size, "dec" to fx.reeverb2.decay, "dmp" to fx.reeverb2.damping,
            "df" to fx.reeverb2.diffusion, "sep" to fx.reeverb2.separation, "dry" to fx.reeverb2.dry, "er" to fx.reeverb2.er, "wet" to fx.reeverb2.wet))
        put("stereoWidth", JSONObject().apply {
            val p = fx.stereoWidth
            put("en", p.enabled); put("sw", p.modeSwap); put("d", p.delayMs.toDouble())
            put("l", p.lowWidth.toDouble()); put("m", p.midWidth.toDouble()); put("h", p.highWidth.toDouble()); put("o", p.outputGain.toDouble())
        })
        put("stealthDelay", JSONObject().apply {
            val p = fx.stealthDelay
            put("en", p.enabled); put("mode", p.mode); put("t", p.timeMs.toDouble()); put("fb", p.feedback.toDouble())
            put("lc", p.lowCutHz.toDouble()); put("hc", p.highCutHz.toDouble()); put("w", p.width.toDouble())
            put("df", p.diffusion.toDouble()); put("ov", p.overdrive.toDouble()); put("dk", p.ducking.toDouble())
            put("mc", p.modCutoff.toDouble()); put("md", p.modDepth.toDouble()); put("mr", p.modRateHz.toDouble())
            put("m", p.mix.toDouble()); put("o", p.outputGain.toDouble())
        })
        put("okDriver", encFlags(fx.okDriver.enabled, "a" to fx.okDriver.amount))
        put("okFilter", encFlags(fx.okFilter.enabled, "a" to fx.okFilter.amount))
        put("okLouder", encFlags(fx.okLouder.enabled, "a" to fx.okLouder.amount))
        put("okBrighter", encFlags(fx.okBrighter.enabled, "a" to fx.okBrighter.amount))
        put("okWider", encFlags(fx.okWider.enabled, "a" to fx.okWider.amount))
        put("okSmoother", encFlags(fx.okSmoother.enabled, "a" to fx.okSmoother.amount))
        put("okPumper", encFlags(fx.okPumper.enabled, "a" to fx.okPumper.amount))
        put("flSg", encFlags(fx.flSoundgoodizer.enabled, "m" to fx.flSoundgoodizer.mode.toFloat(), "a" to fx.flSoundgoodizer.amount))
        put("flGb", encFlags(fx.flGrossBeat.enabled, "ts" to fx.flGrossBeat.timeSlot.toFloat(), "vs" to fx.flGrossBeat.volSlot.toFloat(), "tm" to fx.flGrossBeat.timeMix, "vm" to fx.flGrossBeat.volMix))
        put("flTr", encFlags(fx.flTransient.enabled, "a" to fx.flTransient.attack, "r" to fx.flTransient.release, "d" to fx.flTransient.drive, "s" to fx.flTransient.shape))
        put("flEf", encFlags(fx.flEffector.enabled, "m" to fx.flEffector.mode.toFloat(), "x" to fx.flEffector.x, "y" to fx.flEffector.y, "mx" to fx.flEffector.mix))
        put("flBb", encFlags(fx.flBassBoost.enabled, "f" to fx.flBassBoost.freqHz, "a" to fx.flBassBoost.amountDb))
        put("flSq", encFlags(fx.flSqueeze.enabled, "sq" to fx.flSqueeze.squarize, "bc" to fx.flSqueeze.bitcrush, "pr" to fx.flSqueeze.preserve, "mx" to fx.flSqueeze.mix))
        put("flFs", encFlags(fx.flFreqSplitter.enabled, "lh" to fx.flFreqSplitter.lowHz, "hh" to fx.flFreqSplitter.highHz, "ld" to fx.flFreqSplitter.lowDb, "md" to fx.flFreqSplitter.midDb, "hd" to fx.flFreqSplitter.highDb))
        put("flPm", encFlags(fx.flPanOMatic.enabled, "p" to fx.flPanOMatic.pan, "v" to fx.flPanOMatic.vol, "la" to fx.flPanOMatic.lfoAmt, "sp" to fx.flPanOMatic.speedHz, "sh" to fx.flPanOMatic.shape.toFloat(), "tg" to fx.flPanOMatic.target.toFloat()))
    }

    fun decodeTrackFx(o: JSONObject?): TrackFxChain {
        if (o == null) return TrackFxChain()
        val d = TrackFxChain()
        fun obj(k: String) = o.optJSONObject(k)
        fun f(j: JSONObject?, k: String, def: Float) = j?.optDouble(k, def.toDouble())?.toFloat() ?: def
        fun b(j: JSONObject?, k: String, def: Boolean) = j?.optBoolean(k, def) ?: def
        fun i(j: JSONObject?, k: String, def: Int) = j?.optInt(k, def) ?: def

        val gt = obj("grandTune")?.let { j ->
            val sc = runCatching { MusicalScale.valueOf(j.optString("scale", "MAJOR")) }.getOrDefault(MusicalScale.MAJOR)
            val notesArr = j.optJSONArray("notes")
            val notes = if (notesArr != null && notesArr.length() > 0) {
                buildSet { for (x in 0 until notesArr.length()) add(notesArr.optInt(x)) }
            } else sc.intervals
            GrandTuneParams(
                enabled = b(j, "en", false), autoDetect = b(j, "auto", true), rootNote = i(j, "root", 7),
                scale = sc, retuneTimeMs = f(j, "retune", 25f), retuneAmount = f(j, "amt", 1f),
                volumeDb = f(j, "vol", 0f), formantCorr = f(j, "form", 1f), humanize = f(j, "hum", 0.15f),
                vibratoDepth = f(j, "vDep", 0f), vibratoRate = f(j, "vRate", 5f),
                vibratoPreDelayMs = f(j, "vPre", 1000f), vibratoRateDelayMs = f(j, "vRD", 0f),
                enabledNotes = notes, mix = f(j, "mix", 1f)
            )
        } ?: d.grandTune
        val vt = obj("vocalTuneLite")?.let { j ->
            val sc = runCatching { MusicalScale.valueOf(j.optString("scale", "MAJOR")) }.getOrDefault(MusicalScale.MAJOR)
            VocalTuneLiteParams(b(j, "en", false), i(j, "root", 7), sc, f(j, "amt", 0.72f))
        } ?: d.vocalTuneLite
        val hm = obj("harmonizer")?.let { j ->
            HarmonizerParams(b(j, "en", false), f(j, "i1", 4f), f(j, "i2", 7f), f(j, "sp", 0.65f), f(j, "mix", 0.35f))
        } ?: d.harmonizer
        val vh2 = obj("vocalHarmonizer2")?.let { j ->
            val va = j.optJSONArray("voices")
            val voices = mutableListOf<HarmonizerVoice>()
            if (va != null) {
                for (x in 0 until va.length()) {
                    val v = va.optJSONObject(x) ?: continue
                    voices.add(HarmonizerVoice(
                        id = v.optString("id", "v$x"),
                        intervalSemitones = v.optInt("semi", 5),
                        fineTuneCents = v.optDouble("fine", 0.0).toFloat(),
                        delayMs = v.optDouble("dly", 0.0).toFloat(),
                        formantPct = v.optDouble("form", 110.0).toFloat(),
                        gainDb = v.optDouble("gain", -3.0).toFloat(),
                        pan = v.optDouble("pan", 0.0).toFloat(),
                        muted = v.optBoolean("m", false),
                        solo = v.optBoolean("s", false)
                    ))
                }
            }
            VocalHarmonizer2Params(b(j, "en", false), b(j, "auto", true), f(j, "dry", 0f), f(j, "wet", 0f), f(j, "spread", 0.65f), if (voices.isEmpty()) d.vocalHarmonizer2.voices else voices)
        } ?: d.vocalHarmonizer2
        val gh = obj("grandHarmonizer")?.let { j ->
            GrandHarmonizerParams(b(j, "en", false), i(j, "v1", 4), i(j, "v2", 7), i(j, "v3", -12), i(j, "v4", 12), f(j, "form", 0.35f), f(j, "spread", 0.85f), f(j, "mix", 0.42f))
        } ?: d.grandHarmonizer
        val teq = obj("tuneEq")?.let { j -> TuneEqParams(b(j, "en", false), f(j, "lc", 90f), f(j, "w", 1.5f), f(j, "pr", 2.5f), f(j, "air", 2f)) } ?: d.tuneEq
        val ve = obj("vocalEnhancer")?.let { j -> VocalEnhancerParams(b(j, "en", false), f(j, "body", 0.4f), f(j, "cl", 0.55f), f(j, "air", 0.5f), f(j, "mix", 0.75f)) } ?: d.vocalEnhancer
        val de = obj("deEsser")?.let { j -> DeEsserParams(b(j, "en", false), f(j, "f", 6500f), f(j, "t", -22f), f(j, "r", 0.55f)) } ?: d.deEsser
        val gde = obj("grandDeEsser")?.let { j -> GrandDeEsserParams(b(j, "en", false), f(j, "f", 6800f), f(j, "t", -24f), f(j, "a", 0.65f), f(j, "sm", 0.6f)) } ?: d.grandDeEsser
        val vl = obj("vocalLeveler")?.let { j -> VocalLevelerParams(b(j, "en", false), f(j, "tgt", -14f), f(j, "spd", 0.45f), f(j, "rng", 12f)) } ?: d.vocalLeveler
        val peq = obj("peq2")?.let { j ->
            val ba = j.optJSONArray("bands")
            val bands = mutableListOf<EqBand>()
            if (ba != null) {
                for (x in 0 until ba.length()) {
                    val v = ba.optJSONObject(x) ?: continue
                    val ft = runCatching { FilterType.valueOf(v.optString("type", "PEAK")) }.getOrDefault(FilterType.PEAK)
                    bands.add(EqBand(v.optDouble("f", 1000.0).toFloat(), v.optDouble("g", 0.0).toFloat(), v.optDouble("q", 1.4).toFloat(), ft))
                }
            }
            Peq2Params(b(j, "en", false), if (bands.isEmpty()) d.peq2.bands else bands)
        } ?: d.peq2
        val geq = obj("grandEq")?.let { j ->
            GrandEqParams(b(j, "en", false), f(j, "l", 0.5f), f(j, "lm", 0f), f(j, "m", 0f), f(j, "hm", 0.8f), f(j, "air", 1.5f), f(j, "tilt", 0f), f(j, "w", 0.25f), f(j, "sw", 0.2f))
        } ?: d.grandEq
        val e3 = obj("eq3Band")?.let { j -> ThreeBandEqParams(b(j, "en", false), f(j, "l", 0f), f(j, "m", 0f), f(j, "mf", 1200f), f(j, "h", 0f)) } ?: d.eq3Band
        val e4 = obj("eq4Band")?.let { j -> FourBandEqParams(b(j, "en", false), f(j, "l", 0f), f(j, "lm", 0f), f(j, "hm", 0f), f(j, "h", 0f), f(j, "lf", 120f), f(j, "mf", 1000f), f(j, "hf", 7500f)) } ?: d.eq4Band
        val deq = obj("dynamicEq")?.let { j -> DynamicEqParams(b(j, "en", false), f(j, "l", 0f), f(j, "mf", 2400f), f(j, "mt", -18f), f(j, "mr", -6f), f(j, "h", 1.5f)) } ?: d.dynamicEq
        val cp = obj("compressor")?.let { j ->
            CompressorParams(b(j, "en", false), f(j, "t", -18f), f(j, "r", 3.2f), f(j, "a", 3f), f(j, "rel", 120f), f(j, "k", 6f), f(j, "rng", 24f), f(j, "hld", 2f), f(j, "m", 2f), f(j, "amt", 1f), b(j, "la", true), b(j, "ad", true))
        } ?: d.compressor
        val gcp = obj("grandCompressor")?.let { j ->
            GrandCompressorParams(b(j, "en", false), f(j, "t", -19f), f(j, "r", 4.5f), f(j, "a", 8f), f(j, "rel", 120f), f(j, "k", 6f), f(j, "m", 4f), f(j, "sc", 0.55f), f(j, "w", 0.35f), f(j, "mix", 1f))
        } ?: d.grandCompressor
        val mb = obj("multibandComp")?.let { j ->
            MultibandCompParams(
                b(j, "en", false), f(j, "lt", -18f), f(j, "mt", -20f), f(j, "ht", -22f),
                f(j, "lr", 3.2f), f(j, "mr", 2.8f), f(j, "hr", 3.6f),
                f(j, "lg", 1f), f(j, "mg", 0f), f(j, "hg", 1.5f),
                f(j, "st", -16f), f(j, "pt", -20f),
                f(j, "lx", 250f), f(j, "hx", 3600f)
            )
        } ?: d.multibandComp
        val okp = obj("oneKnobPunchy")?.let { j -> OneKnobPunchyParams(b(j, "en", false), f(j, "p", 0.45f)) } ?: d.oneKnobPunchy
        val gt2 = obj("gateExpander")?.let { j -> GateExpanderParams(b(j, "en", false), f(j, "t", -38f), f(j, "r", 6f), f(j, "a", 4f), f(j, "rel", 95f)) } ?: d.gateExpander
        val ggt = obj("grandGate")?.let { j -> GrandGateParams(b(j, "en", false), f(j, "t", -42f), f(j, "h", 5f), f(j, "rng", -32f), f(j, "a", 3f), f(j, "hld", 55f), f(j, "rel", 180f)) } ?: d.grandGate
        val lim = obj("limiter")?.let { j -> LimiterParams(b(j, "en", false), f(j, "t", -3f), f(j, "c", -0.3f), f(j, "rel", 80f)) } ?: d.limiter
        val glim = obj("grandLimiter")?.let { j -> GrandLimiterParams(b(j, "en", false), f(j, "t", -4.5f), f(j, "c", -0.2f), f(j, "rel", 70f), f(j, "p", 0.35f)) } ?: d.grandLimiter
        val den = obj("denoiser")?.let { j -> DenoiserParams(b(j, "en", false), f(j, "t", -46f), f(j, "r", 0.65f), f(j, "s", 0.5f)) } ?: d.denoiser
        val gden = obj("grandDenoiser")?.let { j -> GrandDenoiserParams(b(j, "en", false), f(j, "t", -44f), f(j, "r", 0.72f), f(j, "hg", 0.55f)) } ?: d.grandDenoiser
        val dr = obj("deReverb")?.let { j -> DeReverbParams(b(j, "en", false), f(j, "a", 0.5f), f(j, "s", 0.55f), f(j, "tc", 0.6f)) } ?: d.deReverb
        val sr = decodeReverb(obj("stereoReverb"))
        val grv = obj("grandReverb")?.let { j ->
            GrandReverbParams(b(j, "en", false), f(j, "size", 0.82f), f(j, "dec", 0.78f), f(j, "pre", 32f), f(j, "damp", 0.38f), f(j, "shim", 0.35f), f(j, "mod", 0.45f), f(j, "duck", 0.30f), f(j, "w", 1.35f), f(j, "lc", 150f), f(j, "hc", 11500f), b(j, "frz", false), f(j, "mix", 0.42f))
        } ?: d.grandReverb
        val pp = decodeDelay(obj("pingPongDelay"))
        val gdl = obj("grandDelay")?.let { j ->
            GrandDelayParams(b(j, "en", false), f(j, "tl", 375f), f(j, "tr", 500f), f(j, "fb", 0.52f), b(j, "pp", true), f(j, "md", 0.32f), f(j, "mr", 0.85f), f(j, "drv", 0.25f), f(j, "df", 0.35f), f(j, "duck", 0.38f), f(j, "lc", 160f), f(j, "hc", 7800f), f(j, "mix", 0.38f))
        } ?: d.grandDelay
        val ch = obj("chorus")?.let { j -> ChorusParams(b(j, "en", false), f(j, "r", 0.85f), f(j, "d", 0.45f), f(j, "m", 0.35f)) } ?: d.chorus
        val gch = obj("grandChorus")?.let { j -> GrandChorusParams(b(j, "en", false), f(j, "r", 0.65f), f(j, "d", 0.62f), f(j, "sp", 0.85f), f(j, "m", 0.45f)) } ?: d.grandChorus
        val ce = obj("chorusEnsemble")?.let { j -> ChorusEnsembleParams(b(j, "en", false), f(j, "r", 0.55f), f(j, "d", 0.6f), f(j, "v", 0.7f), f(j, "w", 0.8f), f(j, "m", 0.4f)) } ?: d.chorusEnsemble
        val fl = obj("flanger")?.let { j -> FlangerParams(b(j, "en", false), f(j, "r", 0.35f), f(j, "d", 0.6f), f(j, "fb", 0.5f), f(j, "m", 0.35f)) } ?: d.flanger
        val ph = obj("phaser")?.let { j -> PhaserParams(b(j, "en", false), f(j, "r", 0.4f), f(j, "d", 0.65f), f(j, "fb", 0.45f), f(j, "m", 0.4f)) } ?: d.phaser
        val tr = obj("tremolo")?.let { j -> TremoloParams(b(j, "en", false), f(j, "r", 4.2f), f(j, "d", 0.55f), f(j, "sp", 0.5f)) } ?: d.tremolo
        val ga = obj("guitarAmp")?.let { j -> GuitarAmpParams(b(j, "en", false), f(j, "g", 0.55f), f(j, "b", 0.55f), f(j, "m", 0.5f), f(j, "tr", 0.6f), f(j, "cab", 0.7f), f(j, "mix", 1f)) } ?: d.guitarAmp
        val sat = obj("saturator")?.let { j -> SaturatorParams(b(j, "en", false), f(j, "dr", 0.4f), f(j, "t", 0.55f), f(j, "m", 0.45f)) } ?: d.saturator
        val gsat = obj("grandSaturator")?.let { j -> GrandSaturatorParams(b(j, "en", false), f(j, "dr", 0.42f), f(j, "b", 0.08f), f(j, "tg", 0.45f), f(j, "t", 0.65f), f(j, "m", 0.75f)) } ?: d.grandSaturator
        val tel = obj("telephone")?.let { j -> TelephoneParams(b(j, "en", false), f(j, "lc", 450f), f(j, "hc", 3100f), f(j, "g", 0.35f), f(j, "m", 1f)) } ?: d.telephone
        val uw = obj("underwater")?.let { j -> UnderwaterParams(b(j, "en", false), f(j, "c", 520f), f(j, "res", 0.45f), f(j, "wb", 0.3f), f(j, "m", 1f)) } ?: d.underwater
        val vint = obj("vintage")?.let { j -> VintageParams(b(j, "en", false), f(j, "w", 0.55f), f(j, "wf", 0.30f), f(j, "dr", 0.35f), f(j, "hi", 0.12f), f(j, "m", 0.65f)) } ?: d.vintage
        val hd = obj("hDelay")?.let { j ->
            HDelayParams(b(j, "en", false), f(j, "t", 320f), f(j, "fb", 0.42f), f(j, "an", 0.45f), f(j, "lc", 120f), f(j, "hc", 6500f), f(j, "mr", 0.6f), f(j, "md", 0.25f), b(j, "pp", true), f(j, "m", 0.35f))
        } ?: d.hDelay
        val lp = obj("lovePhilter")?.let { j ->
            LovePhilterParams(b(j, "en", false), i(j, "mode", 0), f(j, "c", 0.58f), f(j, "res", 0.42f), f(j, "env", 0.35f), f(j, "lfo", 1.8f), f(j, "dr", 0.2f), f(j, "m", 0.85f))
        } ?: d.lovePhilter
        val rv2 = obj("reeverb2")?.let { j ->
            Reeverb2Params(b(j, "en", false), f(j, "pre", 24f), f(j, "hc", 9500f), f(j, "lc", 180f), f(j, "sz", 0.62f), f(j, "dec", 0.58f), f(j, "dmp", 0.42f), f(j, "df", 0.72f), f(j, "sep", 0.8f), f(j, "dry", 0.95f), f(j, "er", 0.35f), f(j, "wet", 0.38f))
        } ?: d.reeverb2
        val sw = obj("stereoWidth")?.let { j ->
            StereoWidthParams(b(j, "en", false), b(j, "sw", false), f(j, "d", 12f), f(j, "l", 0.4f), f(j, "m", 0.9f), f(j, "h", 1.25f), f(j, "o", 1f))
        } ?: d.stereoWidth
        val sd = obj("stealthDelay")?.let { j ->
            StealthDelayParams(b(j, "en", false), i(j, "mode", 2), f(j, "t", 360f), f(j, "fb", 0.45f), f(j, "lc", 160f), f(j, "hc", 7200f), f(j, "w", 0.82f), f(j, "df", 0.35f), f(j, "ov", 0.22f), f(j, "dk", 0.3f), f(j, "mc", 0.7f), f(j, "md", 0.3f), f(j, "mr", 0.85f), f(j, "m", 0.36f), f(j, "o", 1f))
        } ?: d.stealthDelay

        return TrackFxChain(
            grandTune = gt, vocalTuneLite = vt, harmonizer = hm, vocalHarmonizer2 = vh2, grandHarmonizer = gh,
            tuneEq = teq, vocalEnhancer = ve, deEsser = de, grandDeEsser = gde, vocalLeveler = vl,
            peq2 = peq, grandEq = geq, eq3Band = e3, eq4Band = e4, dynamicEq = deq,
            compressor = cp, grandCompressor = gcp, multibandComp = mb, oneKnobPunchy = okp,
            gateExpander = gt2, grandGate = ggt, limiter = lim, grandLimiter = glim,
            denoiser = den, grandDenoiser = gden, deReverb = dr,
            stereoReverb = sr, grandReverb = grv, pingPongDelay = pp, grandDelay = gdl,
            chorus = ch, grandChorus = gch, chorusEnsemble = ce, flanger = fl, phaser = ph, tremolo = tr,
            guitarAmp = ga, saturator = sat, grandSaturator = gsat, telephone = tel, underwater = uw,
            vintage = vint, hDelay = hd, lovePhilter = lp, reeverb2 = rv2, stereoWidth = sw, stealthDelay = sd,
            okDriver = obj("okDriver")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.45f)) } ?: d.okDriver,
            okFilter = obj("okFilter")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.50f)) } ?: d.okFilter,
            okLouder = obj("okLouder")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.45f)) } ?: d.okLouder,
            okBrighter = obj("okBrighter")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.50f)) } ?: d.okBrighter,
            okWider = obj("okWider")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.50f)) } ?: d.okWider,
            okSmoother = obj("okSmoother")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.45f)) } ?: d.okSmoother,
            okPumper = obj("okPumper")?.let { OneKnobParams(b(it, "en", false), f(it, "a", 0.40f)) } ?: d.okPumper,
            flSoundgoodizer = obj("flSg")?.let { SoundgoodizerParams(b(it, "en", false), f(it, "m", 0f).toInt(), f(it, "a", 0.55f)) } ?: d.flSoundgoodizer,
            flGrossBeat = obj("flGb")?.let { GrossBeatParams(b(it, "en", false), f(it, "ts", 0f).toInt(), f(it, "vs", 1f).toInt(), f(it, "tm", 0f), f(it, "vm", 0.65f)) } ?: d.flGrossBeat,
            flTransient = obj("flTr")?.let { TransientProcessorParams(b(it, "en", false), f(it, "a", 0.35f), f(it, "r", 0f), f(it, "d", 0.25f), f(it, "s", 0.5f)) } ?: d.flTransient,
            flEffector = obj("flEf")?.let { EffectorParams(b(it, "en", false), f(it, "m", 4f).toInt(), f(it, "x", 0.62f), f(it, "y", 0.38f), f(it, "mx", 0.85f)) } ?: d.flEffector,
            flBassBoost = obj("flBb")?.let { BassBoostParams(b(it, "en", false), f(it, "f", 85f), f(it, "a", 6f)) } ?: d.flBassBoost,
            flSqueeze = obj("flSq")?.let { SqueezeParams(b(it, "en", false), f(it, "sq", 0.35f), f(it, "bc", 0.25f), f(it, "pr", 0.45f), f(it, "mx", 0.7f)) } ?: d.flSqueeze,
            flFreqSplitter = obj("flFs")?.let { FreqSplitterParams(b(it, "en", false), f(it, "lh", 240f), f(it, "hh", 3600f), f(it, "ld", 1.5f), f(it, "md", 0f), f(it, "hd", 1.5f)) } ?: d.flFreqSplitter,
            flPanOMatic = obj("flPm")?.let { PanOMaticParams(b(it, "en", false), f(it, "p", 0f), f(it, "v", 1f), f(it, "la", 0.55f), f(it, "sp", 1.8f), f(it, "sh", 0f).toInt(), f(it, "tg", 0f).toInt()) } ?: d.flPanOMatic
        )
    }

    fun encodeReverb(p: StereoReverbParams) = JSONObject().apply {
        put("en", p.enabled); put("rs", p.roomSize.toDouble()); put("dm", p.damping.toDouble())
        put("pre", p.preDelayMs.toDouble()); put("ms", p.mass.toDouble()); put("dp", p.depth.toDouble())
        put("cp", p.comp.toDouble()); put("w", p.width.toDouble()); put("dry", p.dry.toDouble())
        put("m", p.mix.toDouble()); put("frz", p.freeze)
    }

    fun decodeReverb(j: JSONObject?): StereoReverbParams = if (j == null) StereoReverbParams() else StereoReverbParams(
        enabled = j.optBoolean("en", false),
        roomSize = j.optDouble("rs", 0.62).toFloat(),
        damping = j.optDouble("dm", 0.45).toFloat(),
        preDelayMs = j.optDouble("pre", 28.0).toFloat(),
        mass = j.optDouble("ms", 0.72).toFloat(),
        depth = j.optDouble("dp", 0.5).toFloat(),
        comp = j.optDouble("cp", 0.18).toFloat(),
        width = j.optDouble("w", 1.0).toFloat(),
        dry = j.optDouble("dry", 1.0).toFloat(),
        mix = j.optDouble("m", 0.35).toFloat(),
        freeze = j.optBoolean("frz", false)
    )

    fun encodeDelay(p: PingPongDelayParams) = JSONObject().apply {
        put("en", p.enabled); put("t", p.timeMs.toDouble()); put("fb", p.feedback.toDouble())
        put("tn", p.tone.toDouble()); put("m", p.mix.toDouble())
    }

    fun decodeDelay(j: JSONObject?): PingPongDelayParams = if (j == null) PingPongDelayParams(enabled = false) else PingPongDelayParams(
        enabled = j.optBoolean("en", false),
        timeMs = j.optDouble("t", 375.0).toFloat(),
        feedback = j.optDouble("fb", 0.42).toFloat(),
        tone = j.optDouble("tn", 0.6).toFloat(),
        mix = j.optDouble("m", 0.30).toFloat()
    )

    fun encodeMaster(p: MasterParams) = JSONObject().apply {
        put("g", p.gain.toDouble()); put("el", p.eqLowDb.toDouble()); put("elm", p.eqLowMidDb.toDouble())
        put("ehm", p.eqHighMidDb.toDouble()); put("eh", p.eqHighDb.toDouble())
        put("lt", p.limiterThresholdDb.toDouble()); put("lc", p.limiterCeilingDb.toDouble())
        put("lr", p.limiterReleaseMs.toDouble()); put("sw", p.stereoWidth.toDouble())
    }

    fun decodeMaster(j: JSONObject?): MasterParams = if (j == null) MasterParams() else MasterParams(
        gain = j.optDouble("g", 0.85).toFloat(),
        eqLowDb = j.optDouble("el", 0.5).toFloat(),
        eqLowMidDb = j.optDouble("elm", 0.0).toFloat(),
        eqHighMidDb = j.optDouble("ehm", 0.5).toFloat(),
        eqHighDb = j.optDouble("eh", 1.0).toFloat(),
        limiterThresholdDb = j.optDouble("lt", -2.5).toFloat(),
        limiterCeilingDb = j.optDouble("lc", -0.3).toFloat(),
        limiterReleaseMs = j.optDouble("lr", 90.0).toFloat(),
        stereoWidth = j.optDouble("sw", 1.15).toFloat()
    )

    private fun encFlags(enabled: Boolean, vararg kv: Pair<String, Float>) = JSONObject().apply {
        put("en", enabled)
        for ((k, v) in kv) put(k, v.toDouble())
    }
}
