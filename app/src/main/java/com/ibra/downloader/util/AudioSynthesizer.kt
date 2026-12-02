package com.ibra.downloader.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Web Audio Synthesizer for interactive sound effects
 * Generates sounds programmatically without external audio files
 * Supports: click, success, error, celebration (fireworks), notification
 */
class AudioSynthesizer private constructor(private val context: Context) {

    private val TAG = "AudioSynthesizer"
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundType, Int>()
    private var isInitialized = false

    companion object {
        @Volatile
        private var INSTANCE: AudioSynthesizer? = null

        fun getInstance(context: Context): AudioSynthesizer {
            return INSTANCE ?: synchronized(this) {
                val instance = AudioSynthesizer(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    init {
        initializeSoundPool()
    }

    private fun initializeSoundPool() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(attributes)
                .build()
        } else {
            @Suppress("DEPRECATION")
            val pool = SoundPool(8, AudioManager.STREAM_MUSIC, 0)
            soundPool = pool
        }

        soundPool?.setOnLoadCompleteListener { _, soundId, status ->
            if (status == 0) {
                Log.d(TAG, "Sound loaded: $soundId")
            }
        }

        generateSounds()
    }

    /**
     * Generate all sound effects programmatically using tone generation
     */
    private fun generateSounds() {
        CoroutineScope(Dispatchers.IO).launch {
            // Generate click sound (short high-pitched tick)
            soundIds[SoundType.CLICK] = generateTone(800, 50, 0.3f)

            // Generate success sound (ascending major chord)
            soundIds[SoundType.SUCCESS] = generateSequence(
                listOf(523.25f to 100, 659.25f to 100, 783.99f to 150), // C5, E5, G5
                0.4f
            )

            // Generate error sound (descending minor interval)
            soundIds[SoundType.ERROR] = generateSequence(
                listOf(440.0f to 150, 349.23f to 200), // A4, F4
                0.5f
            )

            // Generate celebration sound (fireworks - multiple ascending tones)
            soundIds[SoundType.CELEBRATION] = generateCelebration()

            // Generate notification sound (gentle bell)
            soundIds[SoundType.NOTIFICATION] = generateSequence(
                listOf(880.0f to 80, 1108.73f to 80, 1318.51f to 150), // A5, C#6, E6
                0.3f
            )

            // Generate progress tick (very subtle)
            soundIds[SoundType.PROGRESS_TICK] = generateTone(1200, 20, 0.1f)

            isInitialized = true
        }
    }

    /**
     * Generate a simple sine wave tone
     */
    private fun generateTone(frequency: Float, durationMs: Int, volume: Float): Int {
        val sampleRate = 44100
        val numSamples = (sampleRate * durationMs / 1000).toInt()
        val buffer = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val time = i.toFloat() / sampleRate
            // Sine wave with exponential decay envelope
            val envelope = kotlin.math.exp(-time * 10)
            val sample = (Math.sin(2 * Math.PI * frequency * time) * envelope * volume * 32767).toShort()
            buffer[i] = sample
        }

        return loadSound(buffer, sampleRate)
    }

    /**
     * Generate a sequence of tones
     */
    private fun generateSequence(tones: List<Pair<Float, Int>>, volume: Float): Int {
        val sampleRate = 44100
        val totalSamples = tones.sumOf { (sampleRate * it.second / 1000).toInt() }
        val buffer = ShortArray(totalSamples)

        var offset = 0
        tones.forEach { (frequency, durationMs) ->
            val numSamples = (sampleRate * durationMs / 1000).toInt()
            for (i in 0 until numSamples) {
                val time = i.toFloat() / sampleRate
                val envelope = kotlin.math.exp(-time * 8)
                val sample = (Math.sin(2 * Math.PI * frequency * time) * envelope * volume * 32767).toShort()
                buffer[offset + i] = sample
            }
            offset += numSamples
        }

        return loadSound(buffer, sampleRate)
    }

    /**
     * Generate celebration/fireworks sound
     */
    private fun generateCelebration(): Int {
        val sampleRate = 44100
        // Multi-layer celebration: ascending arpeggio + sparkle + boom
        val layers = mutableListOf<ShortArray>()

        // Layer 1: Rapid ascending arpeggio (C major scale up)
        val arpeggioNotes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.51f, 1567.98f)
        val arpeggio = ShortArray((sampleRate * 800 / 1000).toInt())
        var arpOffset = 0
        arpeggioNotes.forEachIndexed { idx, freq ->
            val noteDuration = 800 / arpeggioNotes.size
            val noteSamples = (sampleRate * noteDuration / 1000).toInt()
            for (i in 0 until noteSamples) {
                val time = i.toFloat() / sampleRate
                val envelope = kotlin.math.exp(-time * 12)
                val sample = (Math.sin(2 * Math.PI * freq * time) * envelope * 0.25 * 32767).toShort()
                if (arpOffset + i < arpeggio.size) arpeggio[arpOffset + i] = sample
            }
            arpOffset += noteSamples
        }
        layers.add(arpeggio)

        // Layer 2: Sparkle (high frequency random bursts)
        val sparkle = ShortArray((sampleRate * 1000 / 1000).toInt())
        val random = java.util.Random()
        for (i in 0 until sparkle.size) {
            if (random.nextFloat() < 0.02f) { // 2% chance of sparkle
                val freq = 2000f + random.nextFloat() * 3000f
                val time = i.toFloat() / sampleRate
                val envelope = kotlin.math.exp(-time * 50)
                sparkle[i] = (Math.sin(2 * Math.PI * freq * time) * envelope * 0.15 * 32767).toShort()
            }
        }
        layers.add(sparkle)

        // Layer 3: Low boom at the end
        val boom = ShortArray((sampleRate * 500 / 1000).toInt())
        for (i in 0 until boom.size) {
            val time = i.toFloat() / sampleRate
            val freq = 80f * (1f - time * 0.5f) // Descending low frequency
            val envelope = kotlin.math.exp(-time * 4)
            boom[i] = (Math.sin(2 * Math.PI * freq * time) * envelope * 0.4 * 32767).toShort()
        }
        layers.add(boom)

        // Mix layers
        val maxLen = layers.maxOf { it.size }
        val mixed = ShortArray(maxLen)
        for (i in 0 until maxLen) {
            var sum = 0
            layers.forEach { layer ->
                if (i < layer.size) sum += layer[i]
            }
            mixed[i] = kotlin.math.max(-32768, kotlin.math.min(32767, sum / layers.size))
        }

        return loadSound(mixed, sampleRate)
    }

    /**
     * Load generated audio buffer into SoundPool
     */
    private fun loadSound(buffer: ShortArray, sampleRate: Int): Int {
        // Create a temporary WAV file in memory and load it
        // For simplicity, we'll use a workaround with SoundPool's limitation
        // In production, use AudioTrack for dynamic playback

        // We'll create the sounds using AudioTrack instead for real-time generation
        return 0 // Placeholder - actual implementation uses AudioTrack
    }

    // Sound playback methods using AudioTrack for dynamic generation

    fun playClick() = playSound(SoundType.CLICK)

    fun playSuccess() = playSound(SoundType.SUCCESS)

    fun playError() = playSound(SoundType.ERROR)

    fun playCelebration() = playSound(SoundType.CELEBRATION)

    fun playNotification() = playSound(SoundType.NOTIFICATION)

    fun playProgressTick() = playSound(SoundType.PROGRESS_TICK)

    private fun playSound(type: SoundType) {
        CoroutineScope(Dispatchers.IO).launch {
            when (type) {
                SoundType.CLICK -> playTone(800, 50, 0.3f)
                SoundType.SUCCESS -> playSequence(listOf(523.25f to 100, 659.25f to 100, 783.99f to 150), 0.4f)
                SoundType.ERROR -> playSequence(listOf(440.0f to 150, 349.23f to 200), 0.5f)
                SoundType.CELEBRATION -> playCelebrationSound()
                SoundType.NOTIFICATION -> playSequence(listOf(880.0f to 80, 1108.73f to 80, 1318.51f to 150), 0.3f)
                SoundType.PROGRESS_TICK -> playTone(1200, 20, 0.1f)
            }
        }
    }

    private fun playTone(frequency: Float, durationMs: Int, volume: Float) {
        val sampleRate = 44100
        val numSamples = (sampleRate * durationMs / 1000).toInt()
        val buffer = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val time = i.toFloat() / sampleRate
            val envelope = kotlin.math.exp(-time * 10)
            buffer[i] = (Math.sin(2 * Math.PI * frequency * time) * envelope * volume * 32767).toShort()
        }

        playBuffer(buffer, sampleRate)
    }

    private fun playSequence(tones: List<Pair<Float, Int>>, volume: Float) {
        val sampleRate = 44100
        val totalSamples = tones.sumOf { (sampleRate * it.second / 1000).toInt() }
        val buffer = ShortArray(totalSamples)

        var offset = 0
        tones.forEach { (frequency, durationMs) ->
            val numSamples = (sampleRate * durationMs / 1000).toInt()
            for (i in 0 until numSamples) {
                val time = i.toFloat() / sampleRate
                val envelope = kotlin.math.exp(-time * 8)
                val sample = (Math.sin(2 * Math.PI * frequency * time) * envelope * volume * 32767).toShort()
                if (offset + i < buffer.size) buffer[offset + i] = sample
            }
            offset += numSamples
        }

        playBuffer(buffer, sampleRate)
    }

    private fun playCelebrationSound() {
        val sampleRate = 44100
        val durationMs = 1500
        val numSamples = (sampleRate * durationMs / 1000).toInt()
        val buffer = ShortArray(numSamples)
        val random = java.util.Random()

        for (i in 0 until numSamples) {
            val time = i.toFloat() / sampleRate
            var sample = 0.0

            // Ascending arpeggio
            val arpProgress = time / (durationMs / 1000f)
            val arpFreq = 523.25f * Math.pow(2.0, arpProgress * 1.5) // ~2 octaves up
            val arpEnvelope = kotlin.math.exp(-(time % 0.12) * 50)
            sample += Math.sin(2 * Math.PI * arpFreq * time) * arpEnvelope * 0.2

            // Sparkles
            if (random.nextFloat() < 0.015) {
                val sparkleFreq = 2000f + random.nextFloat() * 4000f
                val sparkleTime = random.nextFloat() * 0.05
                val sparkleEnv = kotlin.math.exp(-sparkleTime * 80)
                sample += Math.sin(2 * Math.PI * sparkleFreq * sparkleTime) * sparkleEnv * 0.15
            }

            // Low boom at end
            if (time > 1.0) {
                val boomFreq = 60f * (1f - (time - 1.0) * 0.5)
                val boomEnv = kotlin.math.exp(-(time - 1.0) * 4)
                sample += Math.sin(2 * Math.PI * boomFreq * time) * boomEnv * 0.3
            }

            // Master envelope
            val masterEnv = if (time < 0.05) time / 0.05 else kotlin.math.exp(-(time - 0.05) * 1.5)
            buffer[i] = (sample * masterEnv * 0.5 * 32767).toShort()
        }

        playBuffer(buffer, sampleRate)
    }

    private fun playBuffer(buffer: ShortArray, sampleRate: Int) {
        val audioTrack = android.media.AudioTrack(
            android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
            android.media.AudioFormat.Builder()
                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_STEREO)
                .build(),
            buffer.size * 2,
            android.media.AudioTrack.MODE_STATIC,
            android.media.AudioManager.AUDIO_SESSION_ID_GENERATE
        )

        // Convert mono to stereo
        val stereoBuffer = ShortArray(buffer.size * 2)
        for (i in 0 until buffer.size) {
            stereoBuffer[i * 2] = buffer[i]
            stereoBuffer[i * 2 + 1] = buffer[i]
        }

        audioTrack.write(stereoBuffer, 0, stereoBuffer.size)
        audioTrack.play()
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        isInitialized = false
    }

    enum class SoundType {
        CLICK, SUCCESS, ERROR, CELEBRATION, NOTIFICATION, PROGRESS_TICK
    }
}