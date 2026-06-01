package com.example.utils

import android.media.AudioFormat
import android.media.AudioManager as AndroidSystemAudio
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import kotlin.math.sin

class AudioManager {
    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val TAG = "FlowAudioManager"
    private var isPlaying = false

    private val sampleRate = 22050
    private val buffSize = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).let { if (it <= 0) 4096 else it }

    fun playProceduralMusic(style: String) {
        stop()
        isPlaying = true

        val freqs = when (style.lowercase()) {
            "ambient" -> doubleArrayOf(261.63, 329.63, 392.00, 523.25) // C chord pad
            "electronic" -> doubleArrayOf(146.83, 220.00, 293.66, 369.99) // Synth D chord, modern rhythmic
            "cinematic" -> doubleArrayOf(220.00, 277.18, 329.63, 440.00) // A minor / A Major rich progression
            "orchestral" -> doubleArrayOf(196.00, 246.94, 293.66, 392.00) // G chord brass pad
            "lofi" -> doubleArrayOf(164.81, 207.65, 246.94, 329.63) // Warm E minor jazz chord
            else -> doubleArrayOf(440.00)
        }

        // Generate procedural wave in a background coroutine
        synthJob = scope.launch {
            try {
                audioTrack = AudioTrack(
                    AndroidSystemAudio.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    buffSize,
                    AudioTrack.MODE_STREAM
                )

                audioTrack?.play()
                val shortBuffer = ShortArray(buffSize)
                var phase = 0.0

                // Generate notes/swells dynamically over time
                while (isActive && isPlaying) {
                    val currentTimeMs = System.currentTimeMillis()
                    // Create slow swell profile
                    val swell = sin(currentTimeMs.toDouble() / 1500.0) * 0.5 + 0.5
                    
                    // Lofi or Electronic have more rhythmic pacing
                    val beatTime = if (style.lowercase() == "lofi" || style.lowercase() == "electronic") {
                        val pulse = sin(currentTimeMs.toDouble() / 300.0)
                        if (pulse > 0.8) 0.8 else 0.3
                    } else 1.0

                    // Combine frequencies of the chord
                    for (i in shortBuffer.indices) {
                        var sample = 0.0
                        for (freq in freqs) {
                            sample += sin(phase * freq)
                        }
                        
                        phase += 2.0 * Math.PI / sampleRate
                        if (phase > 2.0 * Math.PI) {
                            phase -= 2.0 * Math.PI
                        }

                        // Scale sample and apply volume envelope
                        val finalSample = (sample / freqs.size * 32767.0 * swell * 0.15 * beatTime).toInt().toShort()
                        shortBuffer[i] = finalSample
                    }

                    audioTrack?.write(shortBuffer, 0, shortBuffer.size)
                    yield()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Procedural audio synthesis error", e)
            }
        }
    }

    fun stop() {
        isPlaying = false
        synthJob?.cancel()
        synthJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            // Suppress secondary release trace
        }
        audioTrack = null
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
