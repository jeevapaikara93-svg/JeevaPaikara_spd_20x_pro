package com.example.audio

import com.example.model.BuiltinSound
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure-Kotlin offline PCM WAV synthesizer generating 44 studio-grade 44.1 kHz 16-bit drum & percussion samples.
 */
object DrumSynthesizer {
    private const val SAMPLE_RATE = 44100
    private const val TWO_PI = 2.0 * PI
    private const val VERSION_TAG = "v2_spd20x"

    const val METRO_HIGH_ID = "metro_high"
    const val METRO_LOW_ID = "metro_low"

    fun ensureBuiltinSoundsGenerated(outputDir: File): Map<String, File> {
        if (!outputDir.exists()) outputDir.mkdirs()
        val marker = File(outputDir, ".synth_$VERSION_TAG")
        val ready = marker.exists()

        val result = mutableMapOf<String, File>()
        for (sound in BuiltinSound.entries) {
            val wavFile = File(outputDir, "${sound.id}.wav")
            if (!ready || !wavFile.exists() || wavFile.length() < 64L) {
                val samples = synthesizeBuiltin(sound)
                writeWav(wavFile, samples)
            }
            result[sound.soundUriId] = wavFile
        }

        val metroHigh = File(outputDir, "$METRO_HIGH_ID.wav")
        if (!ready || !metroHigh.exists()) {
            writeWav(metroHigh, synthesizeMetronomeClick(accent = true))
        }
        result["internal:$METRO_HIGH_ID"] = metroHigh

        val metroLow = File(outputDir, "$METRO_LOW_ID.wav")
        if (!ready || !metroLow.exists()) {
            writeWav(metroLow, synthesizeMetronomeClick(accent = false))
        }
        result["internal:$METRO_LOW_ID"] = metroLow

        if (!ready) {
            marker.writeText(VERSION_TAG)
        }
        return result
    }

    private fun synthesizeBuiltin(sound: BuiltinSound): FloatArray {
        return when (sound) {
            BuiltinSound.ACOUSTIC_KICK -> synthKick(startHz = 140.0, endHz = 48.0, pitchDecay = 0.045, ampDecay = 0.28, clickLevel = 0.35, drive = 1.6, durationSec = 0.42)
            BuiltinSound.SUB_808_KICK -> synthKick(startHz = 115.0, endHz = 35.0, pitchDecay = 0.065, ampDecay = 0.62, clickLevel = 0.16, drive = 1.4, durationSec = 0.85)
            BuiltinSound.ROCK_KICK -> synthKick(startHz = 165.0, endHz = 54.0, pitchDecay = 0.035, ampDecay = 0.24, clickLevel = 0.55, drive = 2.0, durationSec = 0.38)
            BuiltinSound.DANCE_KICK -> synthKick(startHz = 190.0, endHz = 44.0, pitchDecay = 0.040, ampDecay = 0.34, clickLevel = 0.48, drive = 2.2, durationSec = 0.46)
            BuiltinSound.BASS_DROP -> synthKick(startHz = 95.0, endHz = 28.0, pitchDecay = 0.22, ampDecay = 0.95, clickLevel = 0.08, drive = 1.25, durationSec = 1.35)

            BuiltinSound.ACOUSTIC_SNARE -> synthSnare(bodyHz = 188.0, bodyDecay = 0.11, noiseDecay = 0.21, snappy = 0.72, durationSec = 0.36)
            BuiltinSound.TIGHT_SNARE -> synthSnare(bodyHz = 235.0, bodyDecay = 0.08, noiseDecay = 0.13, snappy = 0.85, durationSec = 0.24)
            BuiltinSound.SNARE_808 -> synthSnare(bodyHz = 175.0, bodyDecay = 0.09, noiseDecay = 0.18, snappy = 0.90, durationSec = 0.28)
            BuiltinSound.RIMSHOT -> synthRimshot()
            BuiltinSound.SIDE_STICK -> synthWoodPerc(baseHz = 820.0, secondHz = 1340.0, decay = 0.032, durationSec = 0.09)

            BuiltinSound.CLOSED_HAT -> synthHiHat(decay = 0.055, brightness = 0.9, durationSec = 0.11)
            BuiltinSound.OPEN_HAT -> synthHiHat(decay = 0.42, brightness = 0.85, durationSec = 0.72)
            BuiltinSound.PEDAL_HAT -> synthHiHat(decay = 0.085, brightness = 0.72, durationSec = 0.16)
            BuiltinSound.CRASH_CYMBAL -> synthCymbal(decay = 1.15, bellFreq = 620.0, durationSec = 1.85)
            BuiltinSound.RIDE_CYMBAL -> synthCymbal(decay = 0.75, bellFreq = 1120.0, durationSec = 1.35, pingEmphasis = 0.45)
            BuiltinSound.SPLASH_CYMBAL -> synthCymbal(decay = 0.42, bellFreq = 890.0, durationSec = 0.82)
            BuiltinSound.CHINA_CYMBAL -> synthCymbal(decay = 0.68, bellFreq = 510.0, durationSec = 1.25, pingEmphasis = 0.28)

            BuiltinSound.HIGH_TOM -> synthTom(startHz = 250.0, endHz = 148.0, decay = 0.24, durationSec = 0.38)
            BuiltinSound.MID_TOM -> synthTom(startHz = 195.0, endHz = 110.0, decay = 0.28, durationSec = 0.44)
            BuiltinSound.LOW_TOM -> synthTom(startHz = 145.0, endHz = 78.0, decay = 0.34, durationSec = 0.52)
            BuiltinSound.FLOOR_TOM -> synthTom(startHz = 110.0, endHz = 54.0, decay = 0.44, durationSec = 0.68)

            BuiltinSound.HAND_CLAP -> synthClap(tailDecay = 0.18, tight = false)
            BuiltinSound.CLAP_808 -> synthClap(tailDecay = 0.13, tight = true)
            BuiltinSound.COWBELL -> synthCowbell()
            BuiltinSound.LASER_ZAP -> synthLaserZap()
            BuiltinSound.SYNTH_BASS -> synthFmStab()
            BuiltinSound.AGOGO_HIGH -> synthBell(baseHz = 1180.0, ratio = 1.48, decay = 0.26, durationSec = 0.48)

            BuiltinSound.TABLA_NA -> synthTablaTreble(baseHz = 392.0, overtoneRatio = 1.5, decay = 0.34, slapNoise = 0.18)
            BuiltinSound.TABLA_TIN -> synthTablaTreble(baseHz = 349.0, overtoneRatio = 2.0, decay = 0.48, slapNoise = 0.10)
            BuiltinSound.TABLA_TIT -> synthMutedSlap(baseHz = 310.0, decay = 0.038)
            BuiltinSound.TABLA_GE -> synthTablaBayanGe()
            BuiltinSound.TABLA_KE -> synthMutedSlap(baseHz = 180.0, decay = 0.055)
            BuiltinSound.DHOLAK_TREBLE -> synthTablaTreble(baseHz = 440.0, overtoneRatio = 1.58, decay = 0.22, slapNoise = 0.32)
            BuiltinSound.DHOLAK_BASS -> synthKick(startHz = 152.0, endHz = 74.0, pitchDecay = 0.06, ampDecay = 0.28, clickLevel = 0.22, drive = 1.35, durationSec = 0.42)
            BuiltinSound.DHOL_TA -> synthDholTa()
            BuiltinSound.MANJIRA_BELL -> synthBell(baseHz = 2640.0, ratio = 1.51, decay = 0.45, durationSec = 0.85)
            BuiltinSound.CONGA_SLAP -> synthConga(startHz = 360.0, endHz = 240.0, decay = 0.16, slapNoise = 0.45)
            BuiltinSound.CONGA_OPEN -> synthConga(startHz = 260.0, endHz = 198.0, decay = 0.32, slapNoise = 0.15)
            BuiltinSound.BONGO_HIGH -> synthConga(startHz = 470.0, endHz = 340.0, decay = 0.15, slapNoise = 0.25)
            BuiltinSound.TIMBALE -> synthTimbale()
            BuiltinSound.GHUNGROO_SHAKER -> synthShaker()
            BuiltinSound.CABASA -> synthShaker(decay = 0.038, durationSec = 0.14)
            BuiltinSound.TAMBOURINE -> synthTambourine()
            BuiltinSound.WOODBLOCK -> synthWoodPerc(baseHz = 780.0, secondHz = 1560.0, decay = 0.055, durationSec = 0.14)
        }
    }

    private fun synthesizeMetronomeClick(accent: Boolean): FloatArray {
        val freq = if (accent) 1680.0 else 1120.0
        val count = (SAMPLE_RATE * 0.06).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t / 0.008)
            val s = sin(TWO_PI * freq * t) + 0.35 * sin(TWO_PI * freq * 2.1 * t)
            out[i] = (s * env * 0.78).toFloat()
        }
        return normalize(out, 0.9f)
    }

    private fun synthKick(
        startHz: Double,
        endHz: Double,
        pitchDecay: Double,
        ampDecay: Double,
        clickLevel: Double,
        drive: Double,
        durationSec: Double
    ): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = endHz + (startHz - endHz) * exp(-t / pitchDecay)
            phase += TWO_PI * freq / SAMPLE_RATE
            val body = sin(phase) * exp(-t / ampDecay)
            val click = (rng.nextDouble(-1.0, 1.0) * 0.5 + sin(TWO_PI * 1800.0 * t)) * exp(-t / 0.004) * clickLevel
            val raw = tanh((body + click) * drive)
            val fadeOut = if (i > count - 440) (count - i) / 440.0 else 1.0
            out[i] = (raw * fadeOut).toFloat()
        }
        return normalize(out, 0.95f)
    }

    private fun synthSnare(
        bodyHz: Double,
        bodyDecay: Double,
        noiseDecay: Double,
        snappy: Double,
        durationSec: Double
    ): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        var phase1 = 0.0
        var phase2 = 0.0
        val rng = Random(101)
        var lastNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val pitch = bodyHz + 120.0 * exp(-t / 0.014)
            phase1 += TWO_PI * pitch / SAMPLE_RATE
            phase2 += TWO_PI * (pitch * 1.52) / SAMPLE_RATE
            val body = (sin(phase1) + 0.45 * sin(phase2)) * exp(-t / bodyDecay)
            val white = rng.nextDouble(-1.0, 1.0)
            val hpNoise = white - 0.65 * lastNoise
            lastNoise = white
            val wire = hpNoise * exp(-t / noiseDecay) * snappy
            val sample = tanh((body * 0.75 + wire * 0.9) * 1.35)
            out[i] = sample.toFloat()
        }
        return normalize(out, 0.92f)
    }

    private fun synthRimshot(): FloatArray {
        val count = (SAMPLE_RATE * 0.18).toInt()
        val out = FloatArray(count)
        val rng = Random(77)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val tone = sin(TWO_PI * 425.0 * t) * exp(-t / 0.025) +
                0.7 * sin(TWO_PI * 1080.0 * t) * exp(-t / 0.015) +
                0.5 * sin(TWO_PI * 1790.0 * t) * exp(-t / 0.008)
            val snap = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.006) * 0.45
            out[i] = tanh((tone + snap) * 1.6).toFloat()
        }
        return normalize(out, 0.92f)
    }

    private fun synthHiHat(decay: Double, brightness: Double, durationSec: Double): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        val freqs = doubleArrayOf(205.3, 304.4, 369.6, 522.7, 540.0, 800.0)
        val rng = Random(303)
        var prev1 = 0.0
        var prev2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var metal = 0.0
            for (f in freqs) {
                val sq = if (sin(TWO_PI * f * t) >= 0.0) 1.0 else -1.0
                metal += sq
            }
            metal /= freqs.size
            val noise = rng.nextDouble(-1.0, 1.0)
            val mixed = metal * 0.55 + noise * 0.45
            val hp1 = mixed - 0.85 * prev1
            prev1 = mixed
            val hp2 = hp1 - 0.72 * prev2
            prev2 = hp1
            val env = exp(-t / decay)
            val fadeOut = if (i > count - 300) (count - i) / 300.0 else 1.0
            out[i] = (hp2 * brightness * env * fadeOut).toFloat()
        }
        return normalize(out, 0.88f)
    }

    private fun synthCymbal(
        decay: Double,
        bellFreq: Double,
        durationSec: Double,
        pingEmphasis: Double = 0.15
    ): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        val freqs = doubleArrayOf(296.0, 412.0, 587.0, 742.0, 918.0, 1210.0)
        val rng = Random(512)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var shimmer = 0.0
            for (f in freqs) {
                shimmer += sin(TWO_PI * f * t + 0.8 * sin(TWO_PI * (f * 1.41) * t))
            }
            shimmer /= freqs.size
            val noise = rng.nextDouble(-1.0, 1.0)
            val hp = (shimmer * 0.5 + noise * 0.5) - 0.78 * prev
            prev = shimmer * 0.5 + noise * 0.5
            val bell = sin(TWO_PI * bellFreq * t) * exp(-t / 0.26) * pingEmphasis
            val env = exp(-t / decay)
            val fadeOut = if (i > count - 2000) (count - i) / 2000.0 else 1.0
            out[i] = ((hp * env + bell) * fadeOut).toFloat()
        }
        return normalize(out, 0.88f)
    }

    private fun synthTom(startHz: Double, endHz: Double, decay: Double, durationSec: Double): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(88)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = endHz + (startHz - endHz) * exp(-t / 0.055)
            phase += TWO_PI * freq / SAMPLE_RATE
            val body = (sin(phase) + 0.25 * sin(phase * 1.5)) * exp(-t / decay)
            val skin = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.008) * 0.22
            out[i] = tanh((body + skin) * 1.3).toFloat()
        }
        return normalize(out, 0.92f)
    }

    private fun synthClap(tailDecay: Double, tight: Boolean): FloatArray {
        val count = (SAMPLE_RATE * 0.42).toInt()
        val out = FloatArray(count)
        val rng = Random(909)
        var lp = 0.0
        var prev = 0.0
        val offsets = if (tight) doubleArrayOf(0.0, 0.009, 0.018, 0.027) else doubleArrayOf(0.0, 0.012, 0.025, 0.039)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var burst = 0.0
            for (idx in offsets.indices) {
                val dt = t - offsets[idx]
                if (dt >= 0.0) {
                    val d = if (idx == offsets.lastIndex) tailDecay else 0.009
                    burst += exp(-dt / d) * (if (idx == offsets.lastIndex) 0.9 else 0.75)
                }
            }
            val n = rng.nextDouble(-1.0, 1.0)
            lp += 0.35 * (n - lp)
            val bp = lp - 0.6 * prev
            prev = lp
            out[i] = tanh(bp * burst * 2.2).toFloat()
        }
        return normalize(out, 0.90f)
    }

    private fun synthCowbell(): FloatArray {
        val count = (SAMPLE_RATE * 0.36).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val sq1 = if (sin(TWO_PI * 540.0 * t) >= 0) 1.0 else -1.0
            val sq2 = if (sin(TWO_PI * 800.0 * t) >= 0) 1.0 else -1.0
            val env = 0.6 * exp(-t / 0.015) + 0.4 * exp(-t / 0.14)
            out[i] = tanh((sq1 * 0.5 + sq2 * 0.5) * env * 1.1).toFloat()
        }
        return normalize(out, 0.85f)
    }

    private fun synthBell(baseHz: Double, ratio: Double, decay: Double, durationSec: Double): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val s = sin(TWO_PI * baseHz * t) * exp(-t / decay) +
                0.55 * sin(TWO_PI * (baseHz * ratio) * t) * exp(-t / (decay * 0.7)) +
                0.30 * sin(TWO_PI * (baseHz * 2.71) * t) * exp(-t / (decay * 0.35))
            out[i] = tanh(s * 1.2).toFloat()
        }
        return normalize(out, 0.88f)
    }

    private fun synthLaserZap(): FloatArray {
        val count = (SAMPLE_RATE * 0.28).toInt()
        val out = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 140.0 + 1850.0 * exp(-t / 0.045)
            phase += TWO_PI * freq / SAMPLE_RATE
            val env = exp(-t / 0.11)
            out[i] = tanh(sin(phase) * env * 1.4).toFloat()
        }
        return normalize(out, 0.88f)
    }

    private fun synthFmStab(): FloatArray {
        val count = (SAMPLE_RATE * 0.32).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val mod = sin(TWO_PI * 220.0 * t) * 2.6 * exp(-t / 0.06)
            val carrier = sin(TWO_PI * 110.0 * t + mod) + 0.45 * sin(TWO_PI * 165.0 * t + mod * 0.5)
            out[i] = tanh(carrier * exp(-t / 0.14) * 1.2).toFloat()
        }
        return normalize(out, 0.90f)
    }

    private fun synthTablaTreble(
        baseHz: Double,
        overtoneRatio: Double,
        decay: Double,
        slapNoise: Double
    ): FloatArray {
        val count = (SAMPLE_RATE * (decay * 2.0)).toInt()
        val out = FloatArray(count)
        val rng = Random(2025)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val pitchBend = 1.0 + 0.06 * exp(-t / 0.012)
            val f1 = baseHz * pitchBend
            val s1 = sin(TWO_PI * f1 * t) * exp(-t / decay)
            val s2 = 0.65 * sin(TWO_PI * (f1 * overtoneRatio) * t) * exp(-t / (decay * 0.72))
            val s3 = 0.35 * sin(TWO_PI * (f1 * 2.98) * t) * exp(-t / (decay * 0.42))
            val slap = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.006) * slapNoise
            out[i] = tanh((s1 + s2 + s3 + slap) * 1.25).toFloat()
        }
        return normalize(out, 0.92f)
    }

    private fun synthTablaBayanGe(): FloatArray {
        val count = (SAMPLE_RATE * 0.68).toInt()
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(707)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 92.0 + 54.0 * exp(-t / 0.035) + 28.0 * sin(PI * (t / 0.32).coerceAtMost(1.0)) * exp(-t / 0.35)
            phase += TWO_PI * freq / SAMPLE_RATE
            val body = (sin(phase) + 0.32 * sin(phase * 2.0)) * exp(-t / 0.34)
            val tap = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.005) * 0.16
            out[i] = tanh((body + tap) * 1.45).toFloat()
        }
        return normalize(out, 0.94f)
    }

    private fun synthMutedSlap(baseHz: Double, decay: Double): FloatArray {
        val count = (SAMPLE_RATE * 0.14).toInt()
        val out = FloatArray(count)
        val rng = Random(313)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val s = sin(TWO_PI * baseHz * t) * exp(-t / decay)
            val n = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.012) * 0.75
            out[i] = tanh((s + n) * 1.4).toFloat()
        }
        return normalize(out, 0.90f)
    }

    private fun synthDholTa(): FloatArray {
        val count = (SAMPLE_RATE * 0.40).toInt()
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(404)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 260.0 + 180.0 * exp(-t / 0.016)
            phase += TWO_PI * freq / SAMPLE_RATE
            val crack = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.015) * 0.65
            val body = (sin(phase) + 0.45 * sin(phase * 1.73)) * exp(-t / 0.14)
            out[i] = tanh((body + crack) * 1.6).toFloat()
        }
        return normalize(out, 0.94f)
    }

    private fun synthConga(startHz: Double, endHz: Double, decay: Double, slapNoise: Double): FloatArray {
        val count = (SAMPLE_RATE * (decay * 2.1)).toInt()
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(616)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = endHz + (startHz - endHz) * exp(-t / 0.025)
            phase += TWO_PI * freq / SAMPLE_RATE
            val body = (sin(phase) + 0.25 * sin(phase * 1.98)) * exp(-t / decay)
            val slap = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.008) * slapNoise
            out[i] = tanh((body + slap) * 1.35).toFloat()
        }
        return normalize(out, 0.92f)
    }

    private fun synthTimbale(): FloatArray {
        val count = (SAMPLE_RATE * 0.42).toInt()
        val out = FloatArray(count)
        val rng = Random(808)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val tone = sin(TWO_PI * 415.0 * t) * exp(-t / 0.16) +
                0.65 * sin(TWO_PI * 760.0 * t) * exp(-t / 0.11) +
                0.4 * sin(TWO_PI * 1320.0 * t) * exp(-t / 0.07)
            val stick = rng.nextDouble(-1.0, 1.0) * exp(-t / 0.005) * 0.35
            out[i] = tanh((tone + stick) * 1.4).toFloat()
        }
        return normalize(out, 0.90f)
    }

    private fun synthShaker(decay: Double = 0.055, durationSec: Double = 0.19): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        val rng = Random(919)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.018).coerceAtMost(1.0)
            val env = attack * exp(-t / decay)
            val jingle = sin(TWO_PI * 4650.0 * t) * 0.25 + sin(TWO_PI * 6120.0 * t) * 0.2
            val n = rng.nextDouble(-1.0, 1.0)
            val hp = n - 0.85 * prev
            prev = n
            out[i] = ((hp * 0.75 + jingle) * env).toFloat()
        }
        return normalize(out, 0.85f)
    }

    private fun synthTambourine(): FloatArray {
        val count = (SAMPLE_RATE * 0.34).toInt()
        val out = FloatArray(count)
        val rng = Random(1212)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextDouble(-1.0, 1.0)
            val hp = n - 0.82 * prev
            prev = n
            val jingle = sin(TWO_PI * 5200.0 * t) + 0.7 * sin(TWO_PI * 6950.0 * t)
            val thump = sin(TWO_PI * 220.0 * t) * exp(-t / 0.03) * 0.35
            val env = exp(-t / 0.11)
            out[i] = tanh(((hp * 0.65 + jingle * 0.35) * env + thump) * 1.2).toFloat()
        }
        return normalize(out, 0.88f)
    }

    private fun synthWoodPerc(
        baseHz: Double,
        secondHz: Double,
        decay: Double,
        durationSec: Double
    ): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val s = sin(TWO_PI * baseHz * t) * exp(-t / decay) +
                0.4 * sin(TWO_PI * secondHz * t) * exp(-t / (decay * 0.6))
            out[i] = tanh(s * 1.3).toFloat()
        }
        return normalize(out, 0.90f)
    }

    private fun normalize(samples: FloatArray, targetPeak: Float): FloatArray {
        var maxVal = 0f
        for (s in samples) {
            val a = kotlin.math.abs(s)
            if (a > maxVal) maxVal = a
        }
        if (maxVal > 1e-5f) {
            val scale = targetPeak / maxVal
            for (i in samples.indices) {
                samples[i] = (samples[i] * scale).coerceIn(-1f, 1f)
            }
        }
        return samples
    }

    private fun writeWav(file: File, samples: FloatArray) {
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteArray(dataSize)
        val pcmBuf = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            val intSample = (s.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            pcmBuf.putShort(intSample)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBytes)
        }
    }
}
