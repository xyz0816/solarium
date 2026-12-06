package com.solarium.hardware

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Precision Tactile & Acoustic Engine (Swiss Watch Escapement × Kyoto Chime)
 * Uses native Android VibrationEffect primitives/waveforms + procedural PCM wood/glass chimes.
 */
class HapticAcousticEngine(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    var soundEnabled: Boolean = true
    private val scope = CoroutineScope(Dispatchers.Default)

    /** Crisp horological watch-crown tick when scrubbing Chrono Ring or tilting milestones */
    fun tickCrown(pitchRatio: Float = 1.0f) {
        vibrateSafely {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                    .compose()
            } else {
                VibrationEffect.createOneShot(8, 85)
            }
        }
        if (soundEnabled) playSoftTone(freqHz = 780.0 * pitchRatio.coerceIn(0.65f, 1.45f), durationMs = 28, gain = 0.14)
    }

    /** Synthesizes real Coingecko market telemetry into an eyes-free pocket haptic heartbeat */
    fun playMarketHeartbeat(pattern: String, bpm: Int = 68) {
        val beatGap = (60_000L / bpm.coerceIn(52, 100)).coerceIn(380L, 850L) / 3L
        vibrateSafely {
            when (pattern) {
                "rising_bloom" -> VibrationEffect.createWaveform(
                    longArrayOf(0, 18, beatGap, 24, beatGap, 40),
                    intArrayOf(0, 75, 0, 145, 0, 225),
                    -1,
                )
                "volatile_pulse" -> VibrationEffect.createWaveform(
                    longArrayOf(0, 42, 95, 42, 140, 56),
                    intArrayOf(0, 210, 0, 210, 0, 255),
                    -1,
                )
                else -> VibrationEffect.createWaveform(
                    longArrayOf(0, 22, beatGap, 18),
                    intArrayOf(0, 125, 0, 85),
                    -1,
                )
            }
        }
        if (soundEnabled) {
            val baseFreq = when (pattern) {
                "rising_bloom" -> 523.25 // C5 warm bloom
                "volatile_pulse" -> 293.66 // D4 resonant knock
                else -> 392.00 // G4 calm tide
            }
            playSoftTone(freqHz = baseFreq, durationMs = 130, gain = 0.18)
        }
    }

    /** Crisp botanical shear snip when pruning a real detected spoofed spam airdrop */
    fun playPruneSnip() {
        vibrateSafely {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.7f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f, 35)
                    .compose()
            } else {
                VibrationEffect.createWaveform(longArrayOf(0, 14, 30, 22), intArrayOf(0, 110, 0, 210), -1)
            }
        }
        if (soundEnabled) playSoftTone(freqHz = 987.77, durationMs = 65, gain = 0.16)
    }

    /** Escalating resistance tick during Hold-to-Seal ceramic dial press */
    fun playSealStep(progress: Float) {
        val amp = (65 + progress * 175).toInt().coerceIn(60, 240)
        vibrateSafely {
            VibrationEffect.createOneShot(10, amp)
        }
        if (soundEnabled) playSoftTone(freqHz = 420.0 + progress * 460.0, durationMs = 24, gain = 0.12)
    }

    /** Authoritative harmonic seal chime after Mobile Wallet Adapter completes cryptographic signature */
    fun playSealCommitted() {
        vibrateSafely {
            VibrationEffect.createWaveform(
                longArrayOf(0, 28, 70, 58),
                intArrayOf(0, 160, 0, 245),
                -1,
            )
        }
        if (soundEnabled) {
            scope.launch {
                playToneSync(523.25, 140, 0.18)
                playToneSync(659.25, 220, 0.18)
            }
        }
    }

    private fun vibrateSafely(builder: () -> VibrationEffect) {
        runCatching {
            val v = vibrator ?: return
            if (v.hasVibrator()) v.vibrate(builder())
        }
    }

    private fun playSoftTone(freqHz: Double, durationMs: Int, gain: Double) {
        scope.launch {
            playToneSync(freqHz, durationMs, gain)
        }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, gain: Double) {
        runCatching {
            val sampleRate = 24_000
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
                val decay = exp(-t * (1000.0 / durationMs) * 4.2)
                // Warm fundamental + gentle 2nd harmonic (marimba/ceramic feel)
                val wave = 0.82 * sin(2.0 * PI * freqHz * t) + 0.18 * sin(2.0 * PI * freqHz * 2.0 * t)
                pcm[i] = (wave * attack * decay * gain * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 18L)
            track.release()
        }
    }
}
