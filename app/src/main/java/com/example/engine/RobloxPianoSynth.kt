package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight offline PCM harmonic piano synthesizer using AudioTrack.
 * Allows audible key testing, chord verification, and live preview without external audio files.
 */
object RobloxPianoSynth {
    private const val TAG = "RobloxPianoSynth"
    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playKeys(keys: List<Char>, durationMs: Int = 180) {
        if (keys.isEmpty()) return
        val clampedDuration = durationMs.coerceIn(50, 900)
        scope.launch {
            playChordPcm(keys, clampedDuration)
        }
    }

    private fun playChordPcm(keys: List<Char>, durationMs: Int) {
        var track: AudioTrack? = null
        try {
            val totalMs = (durationMs + 140).coerceAtMost(1000) // slight natural release tail
            val numSamples = (SAMPLE_RATE * totalMs) / 1000
            val pcm = ShortArray(numSamples)
            val freqs = keys.map { RobloxPianoScale.frequencyHzFor(it) }
            val norm = 0.55 / freqs.size.coerceAtLeast(1).toDouble()

            val attackSamples = (SAMPLE_RATE * 0.008).toInt().coerceAtLeast(1)
            val releaseStart = (SAMPLE_RATE * (durationMs / 1000.0)).toInt().coerceAtMost(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = when {
                    i < attackSamples -> i.toDouble() / attackSamples
                    i < releaseStart -> exp(-2.8 * (t - 0.008))
                    else -> {
                        val relT = (i - releaseStart).toDouble() / (numSamples - releaseStart).coerceAtLeast(1)
                        exp(-2.8 * (durationMs / 1000.0)) * (1.0 - relT).coerceAtLeast(0.0)
                    }
                }

                var sample = 0.0
                for (f in freqs) {
                    // Blend fundamental + warm 2nd & 3rd harmonics for acoustic electric-piano timbre
                    val w = 2.0 * PI * f * t
                    sample += sin(w) * 0.72 + sin(2.0 * w) * 0.21 + sin(3.0 * w) * 0.07
                }
                val scaled = (sample * norm * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = scaled.toShort()
            }

            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val byteSize = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, byteSize))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()

            Thread.sleep(totalMs.toLong() + 25L)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (e: Exception) {
            Log.w(TAG, "Synth playback skipped: ${e.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
                // Ignore AudioTrack release races
            }
        }
    }
}
