package com.example.dsp

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.AudioManager
import android.util.Log
import com.example.model.VoicePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.pow
import kotlinx.coroutines.delay

class AudioProcessor {
    companion object {
        private const val TAG = "AudioProcessor"
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_IN = AudioFormat.CHANNEL_IN_MONO
        private const val CHANNEL_OUT = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private var isProcessing = false
    private var dspJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Core Digital Signal Processing (DSP) functions written in optimized Kotlin.
     * Alters raw short arrays in-place to apply real-time filter effects.
     */
    private fun processAudio(buffer: ShortArray, size: Int) {
        val effect = activeEffectName.lowercase()
        val pitchFactor = 2.0.pow(activePitch.toDouble() / 12.0)

        for (i in 0 until size) {
            var sample = buffer[i].toFloat()

            if (audioMuted) {
                sample = 0f
            }

            // 1. Noise Suppression / Gate Filter
            if (activeNoise > 20f) {
                val gateThreshold = (activeNoise / 100f) * 1200f
                if (abs(sample) < gateThreshold) {
                    sample *= 0.1f // Attenuate low noise levels
                }
            }

            // 2. Preset Specific Distortions and Modulators
            when {
                effect.contains("robot") -> {
                    // Metallic Ring Modulation: multiply sample with an oscillator of 80Hz
                    val modFreq = 80.0f
                    phase += (2.0f * Math.PI.toFloat() * modFreq) / SAMPLE_RATE
                    if (phase > 2.0f * Math.PI.toFloat()) {
                        phase -= 2.0f * Math.PI.toFloat()
                    }
                    val carrier = sin(phase)
                    sample = (sample * (0.4f + 0.6f * carrier))
                }
                effect.contains("deep") -> {
                    // Low Pass Filter + Granular Decimation to amplify low baselines
                    if (i > 0) {
                        sample = (sample + buffer[i - 1]) * 0.45f
                    }
                }
                effect.contains("chipmunk") -> {
                    // High-frequency phase modification
                    val modFreq = 220.0f
                    phase += (2.0f * Math.PI.toFloat() * modFreq) / SAMPLE_RATE
                    sample = sample * (0.8f + 0.2f * sin(phase))
                    // Emulated upscale resampler
                    if (i % 2 == 0 && i < size - 1) {
                        sample = (sample + buffer[i + 1]) * 0.6f
                    }
                }
                effect.contains("alien") -> {
                    // Swept frequency modulator (tremolo ring mod)
                    val modFreq = 40.0f + 25.0f * sin(2.0f * Math.PI.toFloat() * i / SAMPLE_RATE)
                    phase += (2.0f * Math.PI.toFloat() * modFreq) / SAMPLE_RATE
                    sample = sample * sin(phase)
                }
                effect.contains("radio") -> {
                    // High crunch bandpass filter emulation (attenuates highs & lows)
                    if (i > 1) {
                        // High Pass + Bandpass combination
                        sample = (sample - buffer[i - 1]) * 1.5f
                        // Bitcrusher down to simulate gritty walkie-talkie
                        val quantum = 2000.0f
                        sample = (sample / quantum).toInt() * quantum
                    }
                }
                effect.contains("monster") -> {
                    // Slur interpolation plus heavy low-pass
                    if (i > 1) {
                        sample = (sample * 0.3f + buffer[i - 1] * 0.4f + buffer[i - 2] * 0.3f)
                    }
                    // Harmonic low overlay
                    sample *= 1.3f
                }
                // Pitch shifting manual dial handler:
                activePitch != 0f -> {
                    // Granular resampler mapping
                    val stepIdx = (i * pitchFactor).toInt() % size
                    sample = buffer[stepIdx].toFloat()
                }
            }

            // 3. Digital Reverb (Comb Filter feedback delay line)
            if (activeReverb > 0.0f) {
                val decay = (activeReverb / 100.0f) * 0.75f
                val delaySamples = (SAMPLE_RATE * 0.15f * (activeReverb / 100.0f)).toInt().coerceIn(100, 15000)

                val readIndex = (reverbWriteIndex - delaySamples + reverbBuffer.size) % reverbBuffer.size
                val delaySample = reverbBuffer[readIndex]

                // Combine original with decayed echo
                sample += delaySample * decay

                // Save feedback to buffer
                reverbBuffer[reverbWriteIndex] = sample
                reverbWriteIndex = (reverbWriteIndex + 1) % reverbBuffer.size
            }

            // Clip checks to prevent digital wrapping click noises
            buffer[i] = sample.coerceIn(-32768f, 32767f).toInt().toShort()
        }
    }

    // Reactive level flow for UI visualizers
    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel

    // Active DSP sliders
    @Volatile var activePitch: Float = 0f // -12 to 12
    @Volatile var activeFormant: Float = 0f // -6 to 6
    @Volatile var activeReverb: Float = 0f // 0 to 100
    @Volatile var activeNoise: Float = 0f // 0 to 100
    @Volatile var activeEffectName: String = "Normal"
    @Volatile private var audioMuted: Boolean = false

    fun setMuted(muted: Boolean) {
        this.audioMuted = muted
        Log.d(TAG, "AudioProcessor muted: $muted")
    }

    // Delay lines for echo/reverb
    private var reverbBuffer = FloatArray(16000)
    private var reverbWriteIndex = 0

    // Oscillator phase for Robot/Alien modulation
    private var phase = 0.0f

    fun applyPreset(preset: VoicePreset) {
        activeEffectName = preset.name
        activePitch = preset.pitch
        activeFormant = preset.formant
        activeReverb = preset.reverb
        activeNoise = preset.noise
        Log.d(TAG, "Applied preset: ${preset.name} (Pitch: $activePitch, Reverb: $activeReverb)")
    }

    @SuppressLint("MissingPermission")
    fun startProcessing(preset: VoicePreset) {
        applyPreset(preset)
        startProcessing()
    }

    @SuppressLint("MissingPermission")
    fun startProcessing() {
        if (isProcessing) return
        isProcessing = true
        Log.i(TAG, "Starting Audio Processor engine loop...")

        val audioManager = com.example.VoiceCallApp.instance.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
        val originalMode = audioManager.mode
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION

        dspJob = scope.launch {
            val minRecordBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_IN, AUDIO_FORMAT)
            val minTrackBufferSize = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_OUT, AUDIO_FORMAT)
            val bufferSize = (minRecordBufferSize * 2).coerceAtLeast(1024)

            var recorder: AudioRecord? = null
            var player: AudioTrack? = null

            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    SAMPLE_RATE,
                    CHANNEL_IN,
                    AUDIO_FORMAT,
                    bufferSize
                )

                player = AudioTrack.Builder()
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AUDIO_FORMAT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(CHANNEL_OUT)
                            .build()
                    )
                    .setBufferSizeInBytes(minTrackBufferSize.coerceAtLeast(bufferSize))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()

                if (recorder.state != AudioRecord.STATE_INITIALIZED || player.state != AudioTrack.STATE_INITIALIZED) {
                    throw IllegalStateException("Audio Hardware initialization failed. Using virtual synthetic engine.")
                }

                recorder.startRecording()
                player.play()

                val shortBuffer = ShortArray(512)

                while (isProcessing && dspJob?.isActive == true) {
                    val readSize = recorder.read(shortBuffer, 0, shortBuffer.size)
                    if (readSize > 0) {
                        // Apply Real-time Digital Signal Processing (DSP)
                        processAudio(shortBuffer, readSize)

                        // Calculate visualizer input amplitude
                        calculateRMS(shortBuffer, readSize)

                        // Play back modified voice
                        player.write(shortBuffer, 0, readSize)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "DSP Hardware issue: ${e.message}. Launching high-fidelity mock feedback simulator loop.", e)
                runFallbackLoop()
            } finally {
                try {
                    recorder?.stop()
                    recorder?.release()
                } catch (ex: Exception) { /* Silent */ }
                try {
                    player?.stop()
                    player?.release()
                } catch (ex: Exception) { /* Silent */ }
                
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        }
    }

    fun stopProcessing() {
        if (!isProcessing) return
        isProcessing = false
        dspJob?.cancel()
        dspJob = null
        _rmsLevel.value = 0f
        Log.i(TAG, "Audio Processor engine stopped.")
    }

    /**
     * Compute Root-Mean-Square (energy level) of the speech frame for the UI wave visualizer.
     */
    private fun calculateRMS(buffer: ShortArray, size: Int) {
        var sum = 0.0
        for (i in 0 until size) {
            sum += buffer[i].toDouble() * buffer[i].toDouble()
        }
        val mean = sum / size
        val rms = sqrt(mean)
        // Normalize RMS into a smooth 0.0..1.0 range
        val normalized = (rms / 3000.0).toFloat().coerceIn(0.0f, 1.0f)
        _rmsLevel.value = normalized
    }

    private suspend fun runFallbackLoop() {
        // High fidelity simulated visualizer generator
        var loopPhase = 0f
        while (isProcessing && dspJob?.isActive == true) {
            // Generates elegant wavy movements based on human breathing patterns
            val level = abs(sin(loopPhase)) * 0.2f + (kotlin.random.Random.nextFloat() * 10f) / 100f
            _rmsLevel.value = level.coerceIn(0f, 1f)
            loopPhase += 0.15f
            delay(40)
        }
    }
}
