package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.*
import kotlin.math.sin

class SynthAudioPlayer {
    private var isSoundEnabled = true
    private var isMusicEnabled = true
    private var ambientJob: Job? = null
    
    fun setSoundEnabled(enabled: Boolean) {
        isSoundEnabled = enabled
    }

    fun setMusicEnabled(enabled: Boolean) {
        if (isMusicEnabled == enabled) return
        isMusicEnabled = enabled
        if (isMusicEnabled) {
            startAmbientMusic()
        } else {
            stopAmbientMusic()
        }
    }

    fun getSoundEnabled() = isSoundEnabled
    fun getMusicEnabled() = isMusicEnabled

    // Play a procedurally generated sine wave tone
    fun playTone(freqHz: Float, durationMs: Int, volume: Float = 0.5f) {
        if (!isSoundEnabled) return
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val sampleRate = 22050 // Low response frequency is enough for synth and keeps GC low
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val samples = FloatArray(numSamples)
                
                // Generate sine wave with soft bell curve envelope (attack/decay) to prevent clicks
                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i / (sampleRate / freqHz)
                    val envelope = if (i < numSamples * 0.1) {
                        i / (numSamples * 0.1f) // Attack
                    } else if (i > numSamples * 0.6) {
                        (numSamples - i) / (numSamples * 0.4f) // Decay/Release
                    } else {
                        1.0f
                    }
                    samples[i] = (sin(angle).toFloat() * envelope * volume).coerceIn(-1.0f, 1.0f)
                }

                val buffer = ShortArray(numSamples)
                for (i in samples.indices) {
                    buffer[i] = (samples[i] * Short.MAX_VALUE).toInt().toShort()
                }

                val audioTrack = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                
                delay(durationMs.toLong() + 50)
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (e: Exception) {
                    // Ignore
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun playClick() {
        playTone(520f, 40, 0.25f)
    }

    fun playTick() {
        playTone(850f, 20, 0.15f)
    }

    fun playSuccess() {
        CoroutineScope(Dispatchers.Default).launch {
            playTone(392.00f, 110, 0.25f) // G4
            delay(110)
            playTone(523.25f, 110, 0.28f) // C5
            delay(110)
            playTone(659.25f, 110, 0.32f) // E5
            delay(110)
            playTone(783.99f, 110, 0.35f) // G5
            delay(110)
            playTone(1046.50f, 300, 0.42f) // C6
        }
    }

    fun playFailure() {
        CoroutineScope(Dispatchers.Default).launch {
            playTone(180f, 140, 0.4f) // descending bad synth hum
            delay(120)
            playTone(120f, 240, 0.4f)
        }
    }

    fun playDrawFailHint() {
        playTone(330f, 60, 0.15f)
    }

    fun startAmbientMusic() {
        if (!isMusicEnabled) return
        stopAmbientMusic()
        ambientJob = CoroutineScope(Dispatchers.Default).launch {
            // Generative zen scales (C Major pentatonic: C, D, E, G, A)
            val notes = floatArrayOf(
                261.63f, // C4
                293.66f, // D4
                329.63f, // E4
                392.00f, // G4
                440.00f, // A4
                523.25f, // C5
                587.33f, // D5
                659.25f, // E5
                783.99f, // G5
                880.00f  // A5
            )
            while (isActive) {
                if (isMusicEnabled) {
                    // Randomly select a note
                    val noteIdx1 = (notes.indices).random()
                    val duration = (1200..3000).random()
                    val volume = (4..8).random() / 100f // Dampened cozy ambient notes (4% - 8%)
                    playTone(notes[noteIdx1], duration, volume)
                    
                    // Sometimes double-play a harmony note
                    if (Math.random() > 0.6) {
                        delay(200)
                        val noteIdx2 = (notes.indices).random()
                        playTone(notes[noteIdx2], duration, volume * 0.7f)
                    }
                    
                    delay((2500..5000).random().toLong())
                } else {
                    delay(1000)
                }
            }
        }
    }

    fun stopAmbientMusic() {
        ambientJob?.cancel()
        ambientJob = null
    }
}
