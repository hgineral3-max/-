package com.example.audio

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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes crisp, distinct PCM audio tones with zero external asset dependency:
 * - Normal tick: gentle, soft bead click (short low-gain harmonic).
 * - Every 100 dhikr: noticeably louder, bright two-note bell chime (D5 -> A5).
 * - Goal complete: loudest, triumphant 3-note ascending chime chord (C5 -> E5 -> G5 -> C6).
 */
class TasbihSoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 44100

    private val tickPcm: ShortArray by lazy { generateTickPcm() }
    private val hundredPcm: ShortArray by lazy { generateHundredMilestonePcm() }
    private val goalCompletePcm: ShortArray by lazy { generateGoalCompletePcm() }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun playTick(volume: Float = 0.65f) {
        scope.launch { playPcm(tickPcm, volume.coerceIn(0.05f, 0.92f)) }
    }

    fun playHundredMilestone(volume: Float = 0.9f) {
        scope.launch { playPcm(hundredPcm, volume.coerceIn(0.3f, 1.0f)) }
    }

    fun playGoalComplete(volume: Float = 1.0f) {
        scope.launch { playPcm(goalCompletePcm, volume.coerceIn(0.4f, 1.0f)) }
    }

    fun playPauseResumeCue(resumed: Boolean, volume: Float = 0.55f) {
        val pcm = if (resumed) {
            generateNoteSequence(listOf(440.0 to 70, 587.33 to 95), gain = 0.55)
        } else {
            generateNoteSequence(listOf(523.25 to 70, 392.0 to 100), gain = 0.5)
        }
        scope.launch { playPcm(pcm, volume.coerceIn(0.2f, 0.9f)) }
    }

    fun vibrateTick() {
        performVibration(longArrayOf(0, 18), intArrayOf(0, 80))
    }

    fun vibrateHundred() {
        performVibration(longArrayOf(0, 90, 60, 120), intArrayOf(0, 200, 0, 240))
    }

    fun vibrateGoalComplete() {
        performVibration(longArrayOf(0, 150, 70, 150, 70, 280), intArrayOf(0, 255, 0, 255, 0, 255))
    }

    fun vibrateToggle() {
        performVibration(longArrayOf(0, 40), intArrayOf(0, 150))
    }

    private fun performVibration(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        }
    }

    private fun playPcm(samples: ShortArray, gain: Float) {
        var track: AudioTrack? = null
        try {
            val scaled = ShortArray(samples.size) { i ->
                (samples[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val byteSize = scaled.size * 2
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(scaled, 0, scaled.size)
            track.play()

            val durationMs = (samples.size * 1000L / sampleRate) + 80L
            Thread.sleep(durationMs)
        } catch (_: Exception) {
            // Safely ignore transient audio device errors
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun generateTickPcm(): ShortArray {
        // Authentic crisp Tasbih click ("تكة"):
        // sharp short transient snap + tight wooden/bead resonance pitch drop
        val durationSec = 0.042
        val count = (sampleRate * durationSec).toInt()
        val rng = java.util.Random(42L)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            // Sharp initial mechanical snap (0..4ms)
            val snapEnv = exp(-t * 480.0)
            val noiseBurst = (rng.nextDouble() * 2.0 - 1.0) * 0.48
            val snapTone = sin(2.0 * PI * 2450.0 * t) * 0.55

            // Tight wooden/ceramic bead body thump (rapid pitch drop 860Hz -> 380Hz)
            val bodyEnv = exp(-t * 95.0) * (1.0 - exp(-t * 1400.0))
            val bodyFreq = 380.0 + 480.0 * exp(-t * 180.0)
            val bodyTone = sin(2.0 * PI * bodyFreq * t) * 0.72 +
                sin(2.0 * PI * bodyFreq * 2.0 * t) * 0.22

            val sample = (snapEnv * (noiseBurst + snapTone)) * 0.62 + (bodyEnv * bodyTone) * 0.68
            (sample * 0.92 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun generateHundredMilestonePcm(): ShortArray {
        // Distinct louder dual bell chime: D5 (587 Hz) -> A5 (880 Hz)
        val totalSec = 0.62
        val count = (sampleRate * totalSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            if (t < 0.42) {
                val env1 = exp(-t * 7.5) * (1.0 - exp(-t * 260.0))
                sample += env1 * (0.7 * sin(2.0 * PI * 587.33 * t) + 0.3 * sin(2.0 * PI * 1174.66 * t))
            }
            if (t >= 0.16) {
                val t2 = t - 0.16
                val env2 = exp(-t2 * 5.8) * (1.0 - exp(-t2 * 260.0))
                sample += env2 * (0.75 * sin(2.0 * PI * 880.0 * t2) + 0.25 * sin(2.0 * PI * 1760.0 * t2))
            }
            (sample * 0.85 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun generateGoalCompletePcm(): ShortArray {
        // Distinct loudest triumphant harmonic chime: C5 -> E5 -> G5 -> C6
        val notes = listOf(
            0.00 to 523.25,
            0.13 to 659.25,
            0.26 to 783.99,
            0.39 to 1046.50
        )
        val totalSec = 1.25
        val count = (sampleRate * totalSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val tn = t - start
                    val decay = if (freq > 1000.0) 3.4 else 5.2
                    val env = exp(-tn * decay) * (1.0 - exp(-tn * 300.0))
                    sample += env * (
                        0.68 * sin(2.0 * PI * freq * tn) +
                            0.22 * sin(2.0 * PI * freq * 2.0 * tn) +
                            0.10 * sin(2.0 * PI * freq * 3.0 * tn)
                        )
                }
            }
            (sample * 0.58 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun generateNoteSequence(notes: List<Pair<Double, Int>>, gain: Double): ShortArray {
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val result = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
            val n = (sampleRate * ms) / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 16.0) * (1.0 - exp(-t * 320.0))
                val valS = (sin(2.0 * PI * freq * t) * env * gain * Short.MAX_VALUE).toInt()
                if (offset + i < result.size) {
                    result[offset + i] = valS.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            offset += n
        }
        return result
    }
}
