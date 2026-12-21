package com.example.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.compositionLocalOf
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class KitsuneSoundEffect {
    QUIZ_COMPLETE,
    STREAK_MAINTAINED,
    TRYOUT_VICTORY,
    QUEST_CLAIMED,
    CORRECT_ANSWER,
    WRONG_ANSWER
}

/**
 * Lightweight, zero-dependency procedural Japanese-inspired audio synthesizer.
 * Synthesizes warm marimba/koto/bell harmonic tones into cached 16-bit PCM buffers
 * and plays them asynchronously via AudioTrack so playback never blocks Compose frames.
 */
class CelebrationSoundPlayer {

    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "kitsune-sfx").apply { isDaemon = true }
    }
    private val pcmCache = ConcurrentHashMap<KitsuneSoundEffect, ShortArray>()

    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var released: Boolean = false

    fun play(effect: KitsuneSoundEffect) {
        if (!enabled || released) return
        executor.execute {
            if (!enabled || released) return@execute
            runCatching {
                val samples = pcmCache.getOrPut(effect) { synthesize(effect) }
                playPcm(samples)
            }
        }
    }

    fun release() {
        released = true
        runCatching { executor.shutdownNow() }
        pcmCache.clear()
    }

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        val byteCount = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(byteCount)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(minBuf)
            .build()

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = ((samples.size * 1000L) / sampleRate) + 60L
            Thread.sleep(durationMs.coerceIn(120L, 1600L))
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
            runCatching { track.release() }
        }
    }

    private data class ToneNote(
        val freqHz: Double,
        val startSec: Double,
        val durationSec: Double,
        val gain: Double = 0.45,
        val decayRate: Double = 7.0,
        val shimmerHarmonic: Double = 0.25
    )

    private fun synthesize(effect: KitsuneSoundEffect): ShortArray {
        val notes = when (effect) {
            KitsuneSoundEffect.QUIZ_COMPLETE -> listOf(
                // Bright Japanese Yo-scale / pentatonic arpeggio (C5 - E5 - G5 - C6) + warm chord
                ToneNote(523.25, 0.00, 0.24, gain = 0.38, decayRate = 8.5),
                ToneNote(659.25, 0.09, 0.24, gain = 0.40, decayRate = 8.0),
                ToneNote(783.99, 0.18, 0.28, gain = 0.42, decayRate = 7.0),
                ToneNote(1046.50, 0.27, 0.52, gain = 0.46, decayRate = 4.8, shimmerHarmonic = 0.34),
                ToneNote(783.99, 0.27, 0.46, gain = 0.22, decayRate = 5.5, shimmerHarmonic = 0.18)
            )

            KitsuneSoundEffect.STREAK_MAINTAINED -> listOf(
                // Energetic rising flame fanfare (D5 - F#5 - A5 - B5 - D6) with golden bell shimmer
                ToneNote(587.33, 0.00, 0.20, gain = 0.36, decayRate = 9.0),
                ToneNote(739.99, 0.08, 0.20, gain = 0.38, decayRate = 8.5),
                ToneNote(880.00, 0.16, 0.22, gain = 0.42, decayRate = 7.5),
                ToneNote(987.77, 0.24, 0.20, gain = 0.40, decayRate = 7.5),
                ToneNote(1174.66, 0.32, 0.60, gain = 0.48, decayRate = 4.2, shimmerHarmonic = 0.38),
                ToneNote(880.00, 0.32, 0.54, gain = 0.24, decayRate = 5.0, shimmerHarmonic = 0.20),
                ToneNote(587.33, 0.32, 0.50, gain = 0.18, decayRate = 5.2, shimmerHarmonic = 0.12)
            )

            KitsuneSoundEffect.TRYOUT_VICTORY -> listOf(
                // Grand victory chord progression (C5 - D5 - E5 - G5 - C6 + E6 sparkle)
                ToneNote(523.25, 0.00, 0.18, gain = 0.36, decayRate = 9.0),
                ToneNote(587.33, 0.07, 0.18, gain = 0.36, decayRate = 9.0),
                ToneNote(659.25, 0.14, 0.20, gain = 0.38, decayRate = 8.0),
                ToneNote(783.99, 0.21, 0.24, gain = 0.42, decayRate = 7.0),
                ToneNote(1046.50, 0.30, 0.65, gain = 0.46, decayRate = 3.8, shimmerHarmonic = 0.35),
                ToneNote(1318.51, 0.36, 0.58, gain = 0.32, decayRate = 4.2, shimmerHarmonic = 0.30),
                ToneNote(783.99, 0.30, 0.58, gain = 0.22, decayRate = 4.6, shimmerHarmonic = 0.15)
            )

            KitsuneSoundEffect.QUEST_CLAIMED -> listOf(
                // Crisp coin/koban sparkle (A5 - C#6 - E6)
                ToneNote(880.00, 0.00, 0.18, gain = 0.36, decayRate = 9.5, shimmerHarmonic = 0.30),
                ToneNote(1108.73, 0.08, 0.22, gain = 0.38, decayRate = 8.5, shimmerHarmonic = 0.34),
                ToneNote(1318.51, 0.16, 0.46, gain = 0.44, decayRate = 5.2, shimmerHarmonic = 0.38)
            )

            KitsuneSoundEffect.CORRECT_ANSWER -> listOf(
                // Subtle crisp double chime (G5 -> B5)
                ToneNote(783.99, 0.00, 0.12, gain = 0.28, decayRate = 14.0, shimmerHarmonic = 0.20),
                ToneNote(987.77, 0.06, 0.18, gain = 0.32, decayRate = 11.0, shimmerHarmonic = 0.24)
            )

            KitsuneSoundEffect.WRONG_ANSWER -> listOf(
                // Gentle low wooden marimba tap (E4 -> C4)
                ToneNote(329.63, 0.00, 0.11, gain = 0.24, decayRate = 15.0, shimmerHarmonic = 0.08),
                ToneNote(261.63, 0.07, 0.16, gain = 0.24, decayRate = 13.0, shimmerHarmonic = 0.05)
            )
        }

        val totalSeconds = (notes.maxOfOrNull { it.startSec + it.durationSec } ?: 0.3) + 0.04
        val totalSamples = (totalSeconds * sampleRate).toInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * sampleRate).toInt().coerceIn(0, totalSamples - 1)
            val lengthSamples = (note.durationSec * sampleRate).toInt().coerceAtLeast(1)
            val endIdx = (startIdx + lengthSamples).coerceAtMost(totalSamples)
            val attackSamples = (0.006 * sampleRate).toInt().coerceAtLeast(1)

            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val t = localIdx.toDouble() / sampleRate
                val attackEnv = if (localIdx < attackSamples) {
                    localIdx.toDouble() / attackSamples
                } else {
                    1.0
                }
                val releaseEnv = exp(-note.decayRate * t)
                val envelope = attackEnv * releaseEnv

                val fundamental = sin(2.0 * PI * note.freqHz * t)
                val harmonic2 = sin(2.0 * PI * note.freqHz * 2.0 * t) * note.shimmerHarmonic * exp(-4.0 * t)
                val harmonic3 = sin(2.0 * PI * note.freqHz * 3.0 * t) * (note.shimmerHarmonic * 0.45) * exp(-8.0 * t)

                mix[i] += (fundamental + harmonic2 + harmonic3) * envelope * note.gain
            }
        }

        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val clamped = mix[i].coerceIn(-0.95, 0.95)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

val LocalCelebrationSoundPlayer = compositionLocalOf<CelebrationSoundPlayer?> { null }
