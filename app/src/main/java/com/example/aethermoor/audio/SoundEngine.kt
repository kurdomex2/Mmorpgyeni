package com.example.aethermoor.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    SLASH, CRIT, BLOCK, SPELL, LOOT, LEVEL_UP, ENHANCE_SUCCESS, ENHANCE_FAIL, MOUNT, FISH_SPLASH
}

/**
 * Lightweight procedural PCM SFX synthesizer (zero audio file bloat, non-blocking).
 */
class SoundEngine {
    @Volatile
    var enabled: Boolean = true
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun play(effect: SoundEffect) {
        if (!enabled) return
        scope.launch {
            runCatching {
                when (effect) {
                    SoundEffect.SLASH -> playTone(260.0, 140.0, 75, 0.25)
                    SoundEffect.CRIT -> playTone(520.0, 880.0, 110, 0.35)
                    SoundEffect.BLOCK -> playTone(190.0, 110.0, 90, 0.30)
                    SoundEffect.SPELL -> playTone(380.0, 720.0, 130, 0.25)
                    SoundEffect.LOOT -> playTone(660.0, 990.0, 100, 0.22)
                    SoundEffect.LEVEL_UP -> playChord(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 260, 0.32)
                    SoundEffect.ENHANCE_SUCCESS -> playChord(doubleArrayOf(587.33, 880.0, 1174.66), 220, 0.32)
                    SoundEffect.ENHANCE_FAIL -> playTone(220.0, 120.0, 180, 0.28)
                    SoundEffect.MOUNT -> playTone(330.0, 495.0, 140, 0.24)
                    SoundEffect.FISH_SPLASH -> playTone(440.0, 290.0, 120, 0.24)
                }
            }
        }
    }

    private fun playTone(startFreq: Double, endFreq: Double, durationMs: Int, volume: Double) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-3.5 * t)
            samples[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        writeTrack(samples, sampleRate)
    }

    private fun playChord(freqs: DoubleArray, durationMs: Int, volume: Double) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-2.2 * t)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * i / sampleRate)
            }
            val valNorm = (sum / freqs.size) * env * volume
            samples[i] = (valNorm * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        writeTrack(samples, sampleRate)
    }

    private fun writeTrack(samples: ShortArray, sampleRate: Int) {
        val byteLen = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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
            .setBufferSizeInBytes(byteLen)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep((samples.size * 1000L) / sampleRate + 30L)
        track.release()
    }
}
